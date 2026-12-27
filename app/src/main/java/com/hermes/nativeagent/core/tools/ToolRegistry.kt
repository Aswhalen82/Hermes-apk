package com.hermes.nativeagent.core.tools

import com.hermes.nativeagent.core.llm.LlmToolDefinition
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject

class ToolRegistry(
    private val disabledToolsSupplier: () -> Set<String> = { emptySet() },
    private val rootEnabledSupplier: () -> Boolean = { false }
) {
    private val tools = linkedMapOf<String, AgentTool>()
    private val json = Json { ignoreUnknownKeys = true }

    @Synchronized
    fun register(tool: AgentTool) {
        tools[tool.name] = tool
    }

    @Synchronized
    fun replaceMcpTools(prefix: String, newTools: List<AgentTool>) {
        tools.keys.removeAll { it.startsWith(prefix) }
        newTools.forEach { tools[it.name] = it }
    }

    @Synchronized
    fun listAll(): List<AgentTool> = tools.values.toList()

    @Synchronized
    fun listActive(): List<AgentTool> {
        val disabled = disabledToolsSupplier()
        val rootAllowed = rootEnabledSupplier()
        return tools.values.filter { tool ->
            tool.name !in disabled && (!tool.isRootOnly || rootAllowed)
        }
    }

    @Synchronized
    fun find(name: String): AgentTool? = tools[name]

    fun exportDefinitions(): List<LlmToolDefinition> = listActive().map {
        LlmToolDefinition(
            name = it.name,
            description = it.description,
            parametersSchema = it.parametersSchema
        )
    }

    fun parseArgs(rawJson: String): JsonObject =
        runCatching { json.parseToJsonElement(rawJson).jsonObject }
            .getOrDefault(buildJsonObject {})
}
