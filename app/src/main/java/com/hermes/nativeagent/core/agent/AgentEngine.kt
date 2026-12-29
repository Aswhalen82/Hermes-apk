package com.hermes.nativeagent.core.agent

import com.hermes.nativeagent.core.llm.LlmEvent
import com.hermes.nativeagent.core.llm.LlmMessage
import com.hermes.nativeagent.core.llm.LlmRequest
import com.hermes.nativeagent.core.llm.LlmToolCall
import com.hermes.nativeagent.core.llm.ProviderRouter
import com.hermes.nativeagent.core.tools.ApprovalGate
import com.hermes.nativeagent.core.tools.ToolRegistry
import com.hermes.nativeagent.data.model.MessageRole
import com.hermes.nativeagent.data.model.ToolStatus
import com.hermes.nativeagent.data.model.ToolTrace
import com.hermes.nativeagent.data.model.UiMessage
import kotlinx.coroutines.CancellationException

data class AgentRunCallbacks(
    val onStatus: (String) -> Unit,
    val onAssistantUpdated: (UiMessage) -> Unit
)

/**
 * Autonomous multi-step ReAct loop: streams tokens/reasoning, pauses on ApprovalGate when
 * tools require user confirmation, executes tools, records inline diffs, and continues until
 * the model emits a final answer or reaches maxSteps.
 */
class AgentEngine(
    private val router: ProviderRouter,
    private val toolRegistry: ToolRegistry,
    private val approvalGate: ApprovalGate,
    private val promptBuilder: PromptBuilder
) {

    suspend fun runTurn(
        sessionHistory: List<UiMessage>,
        assistantMessageId: String,
        sessionId: String,
        maxSteps: Int,
        temperature: Double,
        remoteGatewayMode: Boolean,
        excludedTools: Set<String> = emptySet(),
        activeTurnImages: List<com.hermes.nativeagent.core.llm.ImageAttachment> = emptyList(),
        personaHint: String = "",
        reasoningEffort: com.hermes.nativeagent.data.model.ReasoningEffort =
            com.hermes.nativeagent.data.model.ReasoningEffort.OFF,
        steerDrain: () -> List<String> = { emptyList() },
        callbacks: AgentRunCallbacks
    ): UiMessage {
        val conversation = mutableListOf<LlmMessage>()
        val systemPrompt = promptBuilder.buildSystemPrompt(remoteGatewayMode, personaHint)
        if (systemPrompt.isNotBlank()) {
            conversation += LlmMessage(role = "system", content = systemPrompt)
        }
        val tail = sessionHistory.takeLast(28)
        val lastUserIdx = tail.indexOfLast { it.role == MessageRole.USER }
        tail.forEachIndexed { idx, msg ->
            when (msg.role) {
                MessageRole.SYSTEM -> if (msg.content.isNotBlank()) {
                    conversation += LlmMessage(
                        role = "system",
                        content = "Ringkasan konteks sebelumnya:\n${msg.content}"
                    )
                }
                MessageRole.USER -> conversation += LlmMessage(
                    role = "user",
                    content = msg.content,
                    images = if (idx == lastUserIdx) activeTurnImages else emptyList()
                )
                MessageRole.ASSISTANT -> if (msg.content.isNotBlank()) {
                    conversation += LlmMessage(role = "assistant", content = msg.content)
                }
                else -> {}
            }
        }

        val accumulatedContent = StringBuilder()
        val accumulatedReasoning = StringBuilder()
        val traces = mutableListOf<ToolTrace>()
        var lastModel = ""

        fun publish(isStreaming: Boolean) {
            callbacks.onAssistantUpdated(
                UiMessage(
                    id = assistantMessageId,
                    sessionId = sessionId,
                    role = MessageRole.ASSISTANT,
                    content = accumulatedContent.toString(),
                    reasoning = accumulatedReasoning.toString(),
                    toolTraces = traces.toList(),
                    modelUsed = lastModel,
                    createdAt = System.currentTimeMillis(),
                    isStreaming = isStreaming
                )
            )
        }

        val toolDefs = if (remoteGatewayMode) emptyList()
        else toolRegistry.exportDefinitions().filterNot { it.name in excludedTools }

        for (step in 1..maxSteps.coerceIn(1, 24)) {
            callbacks.onStatus(if (step == 1) "Berpikir..." else "Melanjutkan langkah $step...")
            val stepText = StringBuilder()
            val pendingCalls = mutableListOf<LlmToolCall>()

            val usedProvider = router.streamWithFailover(
                request = LlmRequest(
                    messages = conversation,
                    tools = toolDefs,
                    temperature = temperature,
                    reasoningEffort = reasoningEffort
                ),
                onProviderSelected = { p ->
                    lastModel = p.model
                    callbacks.onStatus("Memanggil ${p.name}...")
                }
            ) { ev ->
                when (ev) {
                    is LlmEvent.ReasoningDelta -> {
                        accumulatedReasoning.append(ev.text)
                        publish(isStreaming = true)
                    }
                    is LlmEvent.TextDelta -> {
                        if (step > 1 && stepText.isEmpty() && accumulatedContent.isNotEmpty() && !accumulatedContent.endsWith("\n")) {
                            accumulatedContent.append("\n\n")
                        }
                        stepText.append(ev.text)
                        accumulatedContent.append(ev.text)
                        publish(isStreaming = true)
                    }
                    is LlmEvent.ToolCallReady -> {
                        pendingCalls += ev.call
                    }
                    is LlmEvent.Done -> {
                        if (ev.model.isNotBlank()) lastModel = ev.model
                    }
                }
            }
            if (lastModel.isBlank()) lastModel = usedProvider.model

            if (pendingCalls.isEmpty() || remoteGatewayMode) {
                break
            }

            conversation += LlmMessage(
                role = "assistant",
                content = stepText.toString(),
                toolCalls = pendingCalls
            )

            for (call in pendingCalls) {
                val tool = toolRegistry.find(call.name)
                if (tool == null) {
                    val missingTrace = ToolTrace(
                        id = call.id,
                        name = call.name,
                        argumentsJson = call.argumentsJson,
                        output = "Tool '${call.name}' tidak terdaftar.",
                        status = ToolStatus.ERROR
                    )
                    traces += missingTrace
                    publish(isStreaming = true)
                    conversation += LlmMessage(
                        role = "tool",
                        toolCallId = call.id,
                        name = call.name,
                        content = missingTrace.output
                    )
                    continue
                }

                val parsedArgs = toolRegistry.parseArgs(call.argumentsJson)
                val summary = runCatching { tool.summarizeCall(parsedArgs) }.getOrDefault(tool.name)
                val traceIndex = traces.size

                traces += ToolTrace(
                    id = call.id,
                    name = tool.name,
                    argumentsJson = call.argumentsJson,
                    riskLevel = tool.riskLevel,
                    status = ToolStatus.PENDING_APPROVAL
                )
                publish(isStreaming = true)

                val approved = try {
                    if (approvalGate.requiresApproval(tool.riskLevel, tool.isRootOnly)) {
                        callbacks.onStatus("Menunggu izin: $summary")
                    }
                    approvalGate.requestApproval(
                        toolName = tool.name,
                        summary = summary,
                        argumentsJson = call.argumentsJson,
                        riskLevel = tool.riskLevel,
                        isRootOnly = tool.isRootOnly
                    )
                } catch (e: CancellationException) {
                    approvalGate.cancelPending()
                    throw e
                }

                if (!approved) {
                    val deniedOutput = "Aksi '${tool.name}' ditolak oleh pengguna."
                    traces[traceIndex] = traces[traceIndex].copy(
                        output = deniedOutput,
                        status = ToolStatus.DENIED
                    )
                    publish(isStreaming = true)
                    conversation += LlmMessage(
                        role = "tool",
                        toolCallId = call.id,
                        name = tool.name,
                        content = deniedOutput
                    )
                    continue
                }

                val (cat, act) = com.hermes.nativeagent.core.tools.ToolLabels.format(tool.name)
                callbacks.onStatus("$cat · $act...")
                traces[traceIndex] = traces[traceIndex].copy(status = ToolStatus.RUNNING)
                publish(isStreaming = true)

                val startNs = System.nanoTime()
                val result = try {
                    tool.execute(parsedArgs)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    com.hermes.nativeagent.core.tools.ToolResult(
                        output = "Error tool ${tool.name}: ${e.message ?: e.javaClass.simpleName}",
                        isError = true
                    )
                }
                val durationMs = (System.nanoTime() - startNs) / 1_000_000L

                traces[traceIndex] = traces[traceIndex].copy(
                    output = result.output,
                    status = if (result.isError) ToolStatus.ERROR else ToolStatus.SUCCESS,
                    durationMs = durationMs,
                    diffPreview = result.diffPreview
                )
                publish(isStreaming = true)

                conversation += LlmMessage(
                    role = "tool",
                    toolCallId = call.id,
                    name = tool.name,
                    content = result.output
                )
            }

            // Hermes Desktop mid-turn Steer: inject queued user corrections before the next step.
            val steered = steerDrain()
            if (steered.isNotEmpty()) {
                val merged = steered.joinToString("\n")
                conversation += LlmMessage(
                    role = "user",
                    content = "Instruksi lanjutan / koreksi dari pengguna saat ini:\n$merged"
                )
                callbacks.onStatus("Mengikuti arahan baru...")
            }
        }

        val finalMsg = UiMessage(
            id = assistantMessageId,
            sessionId = sessionId,
            role = MessageRole.ASSISTANT,
            content = accumulatedContent.toString().ifBlank { "(Selesai tanpa teks balasan.)" },
            reasoning = accumulatedReasoning.toString(),
            toolTraces = traces.toList(),
            modelUsed = lastModel,
            createdAt = System.currentTimeMillis(),
            isStreaming = false
        )
        callbacks.onAssistantUpdated(finalMsg)
        callbacks.onStatus("Siap")
        return finalMsg
    }
}
