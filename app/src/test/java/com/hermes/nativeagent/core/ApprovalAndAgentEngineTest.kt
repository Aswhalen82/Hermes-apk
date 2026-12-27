package com.hermes.nativeagent.core

import com.hermes.nativeagent.core.agent.AgentEngine
import com.hermes.nativeagent.core.agent.AgentRunCallbacks
import com.hermes.nativeagent.core.agent.PromptBuilder
import com.hermes.nativeagent.core.llm.ActiveEndpoint
import com.hermes.nativeagent.core.llm.ProviderRouter
import com.hermes.nativeagent.core.memory.MemoryManager
import com.hermes.nativeagent.core.skills.SkillManager
import com.hermes.nativeagent.core.tools.AgentTool
import com.hermes.nativeagent.core.tools.ApprovalGate
import com.hermes.nativeagent.core.tools.ToolRegistry
import com.hermes.nativeagent.core.tools.ToolResult
import com.hermes.nativeagent.data.model.ApiDialect
import com.hermes.nativeagent.data.model.ApprovalPolicy
import com.hermes.nativeagent.data.model.MessageRole
import com.hermes.nativeagent.data.model.ProviderConfig
import com.hermes.nativeagent.data.model.RiskLevel
import com.hermes.nativeagent.data.model.ToolStatus
import com.hermes.nativeagent.data.model.UiMessage
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ApprovalAndAgentEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun approvalGateEnforcesPoliciesAndMandatoryRootConfirmation() = runTest {
        val autoSafe = ApprovalGate({ ApprovalPolicy.AUTO_SAFE })
        assertFalse(autoSafe.requiresApproval(RiskLevel.SAFE, isRootOnly = false))
        assertTrue(autoSafe.requiresApproval(RiskLevel.MODERATE, isRootOnly = false))
        assertTrue(autoSafe.requiresApproval(RiskLevel.DANGEROUS, isRootOnly = false))
        assertTrue(autoSafe.requiresApproval(RiskLevel.SAFE, isRootOnly = true))

        val fullAuto = ApprovalGate({ ApprovalPolicy.FULL_AUTO })
        assertFalse(fullAuto.requiresApproval(RiskLevel.DANGEROUS, isRootOnly = false))
        assertTrue(fullAuto.requiresApproval(RiskLevel.DANGEROUS, isRootOnly = true))

        val bgCron = ApprovalGate({ ApprovalPolicy.AUTO_SAFE }, autoDenyInteractive = true)
        assertTrue(bgCron.requestApproval("mem", "ok", "{}", RiskLevel.SAFE, false))
        assertFalse(bgCron.requestApproval("sh", "rm", "{}", RiskLevel.DANGEROUS, false))
    }

    @Test
    fun agentEngineExecutesToolCallLoopAndStreamsFinalReply() = runTest {
        val server = MockWebServer()
        server.start()
        try {
            // Turn 1: model requests echo_ping tool
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "text/event-stream")
                    .setBody(
                        "data: {\"model\":\"mock-hermes\",\"choices\":[{\"delta\":{\"tool_calls\":[{\"index\":0,\"id\":\"tc_1\",\"function\":{\"name\":\"echo_ping\",\"arguments\":\"{\\\"msg\\\":\\\"halo\\\"}\"}}]},\"finish_reason\":\"tool_calls\"}]}\n\n" +
                            "data: [DONE]\n\n"
                    )
            )
            // Turn 2: model returns final reply using tool output
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "text/event-stream")
                    .setBody(
                        "data: {\"model\":\"mock-hermes\",\"choices\":[{\"delta\":{\"content\":\"Hasil ping: PONG halo\"}}]}\n\n" +
                            "data: {\"choices\":[{\"delta\":{},\"finish_reason\":\"stop\"}]}\n\n" +
                            "data: [DONE]\n\n"
                    )
            )

            val mem = MemoryManager(tempFolder.newFolder("mem"))
            val skills = SkillManager(tempFolder.newFolder("skills"))
            val registry = ToolRegistry()
            registry.register(object : AgentTool {
                override val name = "echo_ping"
                override val description = "Echo test tool"
                override val riskLevel = RiskLevel.SAFE
                override val parametersSchema = buildJsonObject {
                    put("type", "object")
                    put("properties", buildJsonObject {})
                }
                override suspend fun execute(args: JsonObject) = ToolResult("PONG halo")
            })

            val endpoint = ActiveEndpoint(
                config = ProviderConfig(
                    id = "mock",
                    name = "Mock",
                    dialect = ApiDialect.OPENAI_COMPATIBLE,
                    baseUrl = server.url("/v1").toString(),
                    model = "mock-hermes",
                    enabled = true
                ),
                apiKey = "test-key"
            )
            val engine = AgentEngine(
                router = ProviderRouter({ listOf(endpoint) }),
                toolRegistry = registry,
                approvalGate = ApprovalGate({ ApprovalPolicy.AUTO_SAFE }),
                promptBuilder = PromptBuilder(mem, skills)
            )

            val result = engine.runTurn(
                sessionHistory = listOf(
                    UiMessage("u1", "s1", MessageRole.USER, "tes ping", createdAt = 1L)
                ),
                assistantMessageId = "a1",
                sessionId = "s1",
                maxSteps = 4,
                temperature = 0.0,
                remoteGatewayMode = false,
                callbacks = AgentRunCallbacks(onStatus = {}, onAssistantUpdated = {})
            )

            assertEquals("Hasil ping: PONG halo", result.content)
            assertEquals("mock-hermes", result.modelUsed)
            assertEquals(1, result.toolTraces.size)
            assertEquals(ToolStatus.SUCCESS, result.toolTraces.first().status)
            assertEquals("PONG halo", result.toolTraces.first().output)
            assertEquals(2, server.requestCount)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun providerRouterFallsOverWhenPrimaryReturnsError() = runTest {
        val failing = MockWebServer()
        val healthy = MockWebServer()
        failing.start()
        healthy.start()
        try {
            failing.enqueue(MockResponse().setResponseCode(500).setBody("""{"error":{"message":"down"}}"""))
            healthy.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "text/event-stream")
                    .setBody("data: {\"model\":\"backup-model\",\"choices\":[{\"delta\":{\"content\":\"OK\"}}]}\n\ndata: [DONE]\n\n")
            )
            val router = ProviderRouter({
                listOf(
                    ActiveEndpoint(ProviderConfig("p1", "Primary", ApiDialect.OPENAI_COMPATIBLE, failing.url("/v1").toString(), "m1", priority = 0), "k1"),
                    ActiveEndpoint(ProviderConfig("p2", "Backup", ApiDialect.OPENAI_COMPATIBLE, healthy.url("/v1").toString(), "backup-model", priority = 1), "k2")
                )
            })
            val mem = MemoryManager(tempFolder.newFolder("mem_fo"))
            val skills = SkillManager(tempFolder.newFolder("skills_fo"))
            val engine = AgentEngine(router, ToolRegistry(), ApprovalGate({ ApprovalPolicy.AUTO_SAFE }), PromptBuilder(mem, skills))

            val reply = engine.runTurn(
                sessionHistory = listOf(UiMessage("u1", "s1", MessageRole.USER, "hi", createdAt = 1L)),
                assistantMessageId = "a1",
                sessionId = "s1",
                maxSteps = 2,
                temperature = 0.0,
                remoteGatewayMode = false,
                callbacks = AgentRunCallbacks({}, {})
            )
            assertEquals("OK", reply.content)
            assertEquals("backup-model", reply.modelUsed)
        } finally {
            failing.shutdown()
            healthy.shutdown()
        }
    }
}
