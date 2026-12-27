package com.hermes.nativeagent.core.tools

import com.hermes.nativeagent.data.model.RiskLevel
import kotlinx.serialization.json.JsonObject

data class ToolResult(
    val output: String,
    val isError: Boolean = false,
    val diffPreview: String? = null
)

interface AgentTool {
    val name: String
    val description: String
    val riskLevel: RiskLevel
    val parametersSchema: JsonObject
    val isRootOnly: Boolean get() = false

    fun summarizeCall(args: JsonObject): String = name

    suspend fun execute(args: JsonObject): ToolResult
}
