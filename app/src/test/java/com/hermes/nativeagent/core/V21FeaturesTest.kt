package com.hermes.nativeagent.core

import com.hermes.nativeagent.core.agent.PromptBuilder
import com.hermes.nativeagent.core.memory.MemoryManager
import com.hermes.nativeagent.core.skills.SkillManager
import com.hermes.nativeagent.core.tools.ApprovalDecision
import com.hermes.nativeagent.core.tools.ApprovalGate
import com.hermes.nativeagent.core.update.UpdateChecker
import com.hermes.nativeagent.data.model.ApprovalPolicy
import com.hermes.nativeagent.data.model.DefaultPersonas
import com.hermes.nativeagent.data.model.RiskLevel
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class V21FeaturesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `UpdateChecker compares semver and strictly validates github hosts`() {
        assertTrue(UpdateChecker.isNewerVersion("2.0.1", "2.1.0"))
        assertTrue(UpdateChecker.isNewerVersion("v2.0.1", "v2.0.2"))
        assertFalse(UpdateChecker.isNewerVersion("2.1.0", "2.1.0"))
        assertFalse(UpdateChecker.isNewerVersion("2.1.0", "2.0.9"))

        assertTrue(UpdateChecker.isTrustedGithubUrl("https://github.com/Aswhalen82/Hermes-apk/releases/tag/v2.1.0"))
        assertTrue(UpdateChecker.isTrustedGithubUrl("https://objects.githubusercontent.com/assets/app.apk"))
        assertFalse(UpdateChecker.isTrustedGithubUrl("http://github.com/Aswhalen82/Hermes-apk"))
        assertFalse(UpdateChecker.isTrustedGithubUrl("https://github.com.evil.com/app.apk"))
        assertFalse(UpdateChecker.isTrustedGithubUrl("https://evil.example/app.apk"))

        val checker = UpdateChecker(OkHttpClient())
        val raw = """
            {
              "tag_name": "v2.2.0",
              "html_url": "https://github.com/Aswhalen82/Hermes-apk/releases/tag/v2.2.0",
              "body": "Fitur baru",
              "assets": [
                {"name": "HermesNative-v2.2.0-release.apk", "browser_download_url": "https://github.com.evil.com/fake.apk"}
              ]
            }
        """.trimIndent()
        val parsed = checker.parseReleaseJson("2.1.0", raw)
        assertTrue(parsed.hasUpdate)
        assertEquals("2.2.0", parsed.latestVersion)
        assertNull(parsed.apkDownloadUrl)
    }

    @Test
    fun `PromptBuilder injects active persona hint cleanly`() {
        val mem = MemoryManager(File(tempFolder.root, "memory"))
        val skills = SkillManager(File(tempFolder.root, "skills"))
        val builder = PromptBuilder(mem, skills)
        val coder = DefaultPersonas.all.first { it.id == "coder" }

        val local = builder.buildSystemPrompt(remoteGatewayMode = false, personaHint = coder.systemInstruction)
        assertTrue(local.contains("## Persona Aktif"))
        assertTrue(local.contains("senior software engineer"))

        val remote = builder.buildSystemPrompt(remoteGatewayMode = true, personaHint = coder.systemInstruction)
        assertTrue(remote.contains("senior software engineer"))
    }

    @Test
    fun `ApprovalGate invokes notification callbacks around user decision`() = runTest {
        var shownTool: String? = null
        var cleared = false
        val gate = ApprovalGate(
            policySupplier = { ApprovalPolicy.ASK_ALL },
            onApprovalRequested = { req -> shownTool = req.toolName },
            onApprovalCleared = { cleared = true }
        )
        val pending = async {
            gate.requestApproval(
                toolName = "shell_exec",
                summary = "Run ls",
                argumentsJson = """{"command":"ls"}""",
                riskLevel = RiskLevel.MODERATE,
                isRootOnly = false
            )
        }
        testScheduler.advanceUntilIdle()
        assertEquals("shell_exec", shownTool)
        gate.resolve(ApprovalDecision.APPROVE_ONCE)
        assertTrue(pending.await())
        assertTrue(cleared)
    }
}
