package com.hermes.nativeagent.core

import com.hermes.nativeagent.core.env.EnvironmentManager
import com.hermes.nativeagent.core.env.ExecutionProfile
import com.hermes.nativeagent.core.llm.HermesGatewayClient
import com.hermes.nativeagent.core.tools.AdvancedParityTools
import com.hermes.nativeagent.core.tools.ProcessRegistry
import com.hermes.nativeagent.core.tools.RuntimeShellPolicy
import com.hermes.nativeagent.core.tools.ToolRegistry
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class HermesV13Test {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun environmentManagerRespectsNonRootRootAndChrootProfiles() {
        val nonRoot = EnvironmentManager.buildShellCommand(
            rawCommand = "ls -la",
            profile = ExecutionProfile.ROOT_SU,
            rootEnabled = false,
            chrootPath = "/data/local/ubuntu"
        )
        assertEquals(listOf("sh", "-c", "ls -la"), nonRoot)

        val sandbox = EnvironmentManager.buildShellCommand(
            rawCommand = "echo hi",
            profile = ExecutionProfile.NON_ROOT_SANDBOX,
            rootEnabled = true,
            chrootPath = ""
        )
        assertEquals(listOf("sh", "-c", "echo hi"), sandbox)

        val rootCmd = EnvironmentManager.buildShellCommand(
            rawCommand = "id",
            profile = ExecutionProfile.ROOT_SU,
            rootEnabled = true,
            chrootPath = ""
        )
        assertEquals("-c", rootCmd[1])
        assertEquals("id", rootCmd[2])

        val chrootCmd = EnvironmentManager.buildShellCommand(
            rawCommand = "python3 --version",
            profile = ExecutionProfile.ROOT_CHROOT,
            rootEnabled = true,
            chrootPath = "/data/local/pocketvps"
        )
        assertTrue(chrootCmd[2].contains("chroot '/data/local/pocketvps' /bin/sh -c 'python3 --version'"))
    }

    @Test
    fun gatewayClientNormalizesRootAndParsesCapabilities() {
        assertEquals(
            "http://127.0.0.1:8642",
            HermesGatewayClient.normalizeRootUrl("http://127.0.0.1:8642/v1/chat/completions")
        )
        val client = HermesGatewayClient(OkHttpClient())
        val skills = client.parseNames("""{"skills":[{"name":"github"},{"slug":"docker"}]}""", "skills")
        assertEquals(listOf("github", "docker"), skills)
        val toolsets = client.parseNames("""{"data":["terminal","browser"]}""", "toolsets")
        assertEquals(listOf("terminal", "browser"), toolsets)
    }

    @Test
    fun fileSearchGrepAndBackgroundProcessToolsWork() = runTest {
        val ws = tempFolder.newFolder("ws")
        File(ws, "alpha.txt").writeText("hello hermes\nline two")
        File(ws, "sub/beta.log").apply {
            parentFile?.mkdirs()
            writeText("error code 42")
        }

        val registry = ToolRegistry()
        val procReg = ProcessRegistry()
        AdvancedParityTools.registerAll(
            registry = registry,
            workspaceDir = ws,
            processRegistry = procReg,
            shellPolicySupplier = {
                RuntimeShellPolicy(
                    profile = ExecutionProfile.NON_ROOT_SANDBOX,
                    rootEnabled = false,
                    chrootPath = "",
                    rootAlwaysConfirm = true
                )
            }
        )

        val search = registry.find("file_search")!!.execute(buildJsonObject { put("query", "beta") })
        assertFalse(search.isError)
        assertTrue(search.output.contains("beta.log"))

        val grep = registry.find("file_grep")!!.execute(buildJsonObject { put("pattern", "hermes") })
        assertFalse(grep.isError)
        assertTrue(grep.output.contains("alpha.txt:1"))

        val bg = registry.find("shell_bg_start")!!.execute(buildJsonObject { put("command", "echo bg_ok") })
        assertFalse(bg.isError)
        val id = Regex("bg_[a-f0-9]+").find(bg.output)!!.value
        Thread.sleep(250)
        val log = registry.find("process_log")!!.execute(buildJsonObject { put("id", id) })
        assertTrue(log.output.contains("bg_ok"))
        assertTrue(registry.find("process_kill")!!.execute(buildJsonObject { put("id", id) }).isError.not())
    }
}
