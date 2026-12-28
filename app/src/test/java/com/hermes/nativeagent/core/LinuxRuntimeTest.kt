package com.hermes.nativeagent.core

import com.hermes.nativeagent.core.linux.TarFileSystemOps
import com.hermes.nativeagent.core.linux.TarGzExtractor
import com.hermes.nativeagent.core.linux.UbuntuRuntimeManager
import com.hermes.nativeagent.data.model.ApiDialect
import com.hermes.nativeagent.data.model.ProviderConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Paths
import java.util.zip.GZIPOutputStream

class LinuxRuntimeTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val jvmFsOps = object : TarFileSystemOps {
        override fun createSymlink(target: String, linkFile: File) {
            if (linkFile.exists() || Files.isSymbolicLink(linkFile.toPath())) linkFile.delete()
            Files.createSymbolicLink(linkFile.toPath(), Paths.get(target))
        }

        override fun createHardlink(existingFile: File, linkFile: File) {
            if (linkFile.exists()) linkFile.delete()
            Files.createLink(linkFile.toPath(), existingFile.toPath())
        }

        override fun setMode(file: File, mode: Int) {
            // Keep JVM test cross-platform safe
            if ((mode and 0x40) != 0) file.setExecutable(true, false)
        }
    }

    @Test
    fun `TarGzExtractor extracts files dirs symlinks hardlinks and verifies sha256`() {
        val archive = File(tempFolder.root, "sample.tar.gz")
        val tarBytes = buildTar {
            addDir("bin/")
            addFile("bin/hello.sh", "#!/bin/sh\necho hi\n", mode = 0b111_101_101)
            addSymlink("bin/hi", "hello.sh")
            addHardlink("bin/hello-link.sh", "bin/hello.sh")
            addLongFile("very/deep/" + "subdir_".repeat(16) + "notes.txt", "deep payload")
        }
        GZIPOutputStream(FileOutputStream(archive)).use { it.write(tarBytes) }

        val sha = TarGzExtractor.sha256Hex(archive)
        val outDir = File(tempFolder.root, "rootfs")
        val stats = TarGzExtractor.extract(archive, outDir, expectedSha256 = sha, fsOps = jvmFsOps)

        assertEquals(2, stats.files)
        assertEquals(1, stats.directories)
        assertEquals(1, stats.symlinks)
        assertEquals(1, stats.hardlinks)
        assertEquals("#!/bin/sh\necho hi\n", File(outDir, "bin/hello.sh").readText())
        assertTrue(Files.isSymbolicLink(File(outDir, "bin/hi").toPath()))
        assertEquals("hello.sh", Files.readSymbolicLink(File(outDir, "bin/hi").toPath()).toString())
        assertEquals("#!/bin/sh\necho hi\n", File(outDir, "bin/hello-link.sh").readText())
        assertTrue(File(outDir, "very/deep/" + "subdir_".repeat(16) + "notes.txt").readText() == "deep payload")
    }

    @Test(expected = SecurityException::class)
    fun `TarGzExtractor rejects checksum mismatch`() {
        val archive = File(tempFolder.root, "bad.tar.gz")
        GZIPOutputStream(FileOutputStream(archive)).use { it.write(buildTar { addFile("a.txt", "ok") }) }
        TarGzExtractor.extract(
            archiveFile = archive,
            destDir = File(tempFolder.root, "out"),
            expectedSha256 = "0".repeat(64),
            fsOps = jvmFsOps
        )
    }

    @Test(expected = SecurityException::class)
    fun `TarGzExtractor blocks path traversal`() {
        val archive = File(tempFolder.root, "evil.tar.gz")
        GZIPOutputStream(FileOutputStream(archive)).use {
            it.write(buildTar { addFile("../escape.txt", "nope") })
        }
        TarGzExtractor.extract(archive, File(tempFolder.root, "safe"), fsOps = jvmFsOps)
    }

    @Test
    fun `UbuntuRuntimeManager builds valid PRoot and Chroot commands`() {
        val prootCmd = UbuntuRuntimeManager.buildProotCommand(
            nativeLibDir = "/data/app/lib/arm64",
            rootfsDir = "/data/user/0/pkg/files/ubuntu-rootfs",
            workspaceDir = "/data/user/0/pkg/files/hermes/workspace",
            shellCommand = "hermes --version",
            extraEnv = mapOf("HERMES_ANDROID_API_KEY" to "abc123", "HERMES_ANDROID_DNS_SERVERS" to "192.168.1.1 8.8.8.8")
        )
        assertEquals("/data/app/lib/arm64/libproot.so", prootCmd[0])
        assertTrue(prootCmd.contains("--link2symlink"))
        assertTrue(prootCmd.contains("--kill-on-exit"))
        assertTrue(prootCmd.contains("-0"))
        assertTrue(prootCmd.contains("/data/user/0/pkg/files/ubuntu-rootfs"))
        assertTrue(prootCmd.contains("/data/user/0/pkg/files/hermes/workspace:/workspace"))
        val envIFlagIdx = prootCmd.indexOf("-i")
        val apiEnvIdx = prootCmd.indexOf("HERMES_ANDROID_API_KEY=abc123")
        val bashIdx = prootCmd.indexOf("/bin/bash")
        assertTrue(envIFlagIdx in 1 until apiEnvIdx && apiEnvIdx < bashIdx)
        assertEquals("hermes --version", prootCmd.last())

        val envNormal = UbuntuRuntimeManager.buildProotEnv("/lib/arm64", "/cache/tmp", noSeccomp = false)
        assertEquals("/lib/arm64/libproot-loader.so", envNormal["PROOT_LOADER"])
        assertEquals("/cache/tmp", envNormal["PROOT_TMP_DIR"])
        assertEquals("/lib/arm64", envNormal["LD_LIBRARY_PATH"])
        assertFalse(envNormal.containsKey("PROOT_NO_SECCOMP"))

        val envCompat = UbuntuRuntimeManager.buildProotEnv("/lib/arm64", "/cache/tmp", noSeccomp = true)
        assertEquals("1", envCompat["PROOT_NO_SECCOMP"])

        val chrootCmd = UbuntuRuntimeManager.buildChrootCommand(
            suBin = "/system/bin/su",
            rootfsDir = "/data/local/hermes-ubuntu",
            workspaceDir = "/data/user/0/pkg/files/ws",
            shellCommand = "echo 'hello world'",
            extraEnv = mapOf("API_SERVER_PORT" to "8642"),
            dnsServers = listOf("2001:4860:4860::8888", "192.168.1.1")
        )
        assertEquals("/system/bin/su", chrootCmd[0])
        assertEquals("-c", chrootCmd[1])
        assertTrue(chrootCmd[2].contains("mountpoint -q"))
        assertTrue(chrootCmd[2].contains("rm -f '/data/local/hermes-ubuntu'/etc/resolv.conf"))
        assertTrue(chrootCmd[2].contains("192.168.1.1"))
        assertTrue(chrootCmd[2].contains("chroot '/data/local/hermes-ubuntu'"))
        assertTrue(chrootCmd[2].contains("API_SERVER_PORT='8642'"))

        val unmount = UbuntuRuntimeManager.buildChrootUnmountScript("/data/local/hermes-ubuntu")
        assertTrue(unmount.indexOf("/workspace") < unmount.indexOf("/dev/pts"))
        assertTrue(unmount.indexOf("/dev/pts") < unmount.indexOf("/proc"))
    }

    @Test
    fun `dns ordering resolv formatting and diagnostic extraction work`() {
        val ordered = UbuntuRuntimeManager.orderDnsServers(
            listOf("2001:4860:4860::8888", "192.168.1.1", "8.8.8.8; rm -rf /", "192.168.1.1", "10.0.0.1")
        )
        assertEquals(listOf("192.168.1.1", "10.0.0.1", "8.8.8.8", "1.1.1.1", "9.9.9.9", "2001:4860:4860::8888"), ordered)

        val resolv = UbuntuRuntimeManager.formatResolvConf(listOf("192.168.1.1"))
        assertTrue(resolv.startsWith("nameserver 192.168.1.1\n"))
        assertTrue(resolv.contains("options timeout:2 attempts:2 single-request\n"))

        val err = UbuntuRuntimeManager.extractDiagnosticError(
            "fatal: unable to access 'https://github.com/NousResearch/hermes-agent.git/': Could not resolve host: github.com"
        )
        assertTrue(err != null && err.contains("Could not resolve host"))
        assertEquals(null, UbuntuRuntimeManager.extractDiagnosticError("[1/4] Mengambil source resmi..."))
    }

    @Test
    fun `safety helpers keys and provider env mapping work`() {
        assertFalse(UbuntuRuntimeManager.isSafeChrootDeletePath("/"))
        assertFalse(UbuntuRuntimeManager.isSafeChrootDeletePath("/data"))
        assertFalse(UbuntuRuntimeManager.isSafeChrootDeletePath("/data/local"))
        assertFalse(UbuntuRuntimeManager.isSafeChrootDeletePath("/data/local/../etc"))
        assertFalse(UbuntuRuntimeManager.isSafeChrootDeletePath("/system/xbin"))
        assertTrue(UbuntuRuntimeManager.isSafeChrootDeletePath("/data/local/hermes-ubuntu"))

        val k1 = UbuntuRuntimeManager.generateApiServerKey()
        val k2 = UbuntuRuntimeManager.generateApiServerKey()
        assertEquals(48, k1.length)
        assertTrue(k1.all { it in '0'..'9' || it in 'a'..'f' })
        assertNotEquals(k1, k2)

        assertEquals(
            "OPENROUTER_API_KEY",
            UbuntuRuntimeManager.providerEnvVar(
                ProviderConfig("1", "OpenRouter", ApiDialect.OPENAI_COMPATIBLE, "https://openrouter.ai/api/v1", "m")
            )
        )
        assertEquals(
            "ANTHROPIC_API_KEY",
            UbuntuRuntimeManager.providerEnvVar(
                ProviderConfig("2", "Claude", ApiDialect.ANTHROPIC_MESSAGES, "https://api.anthropic.com/v1", "m")
            )
        )
        assertEquals(
            "NOUS_API_KEY",
            UbuntuRuntimeManager.providerEnvVar(
                ProviderConfig("3", "Nous Portal", ApiDialect.OPENAI_COMPATIBLE, "https://inference-api.nousresearch.com/v1", "m")
            )
        )
    }

    // Minimal tar writer helper for unit tests
    private class TarBuilder {
        private val out = ByteArrayOutputStream()

        fun addDir(name: String) {
            writeHeader(name, size = 0, mode = 0b111_101_101, type = '5', linkName = "")
        }

        fun addFile(name: String, content: String, mode: Int = 0b110_100_100) {
            val data = content.toByteArray(StandardCharsets.UTF_8)
            writeHeader(name, size = data.size.toLong(), mode = mode, type = '0', linkName = "")
            out.write(data)
            pad(data.size)
        }

        fun addLongFile(longName: String, content: String) {
            val nameBytes = (longName + "\u0000").toByteArray(StandardCharsets.UTF_8)
            writeHeader("././@LongLink", size = nameBytes.size.toLong(), mode = 0, type = 'L', linkName = "")
            out.write(nameBytes)
            pad(nameBytes.size)
            addFile(longName.take(90), content)
        }

        fun addSymlink(name: String, target: String) {
            writeHeader(name, size = 0, mode = 0b111_111_111, type = '2', linkName = target)
        }

        fun addHardlink(name: String, target: String) {
            writeHeader(name, size = 0, mode = 0b110_100_100, type = '1', linkName = target)
        }

        fun finish(): ByteArray {
            out.write(ByteArray(1024))
            return out.toByteArray()
        }

        private fun writeHeader(name: String, size: Long, mode: Int, type: Char, linkName: String) {
            val h = ByteArray(512)
            putAscii(h, 0, 100, name)
            putAscii(h, 100, 8, "%07o".format(mode))
            putAscii(h, 108, 8, "0000000")
            putAscii(h, 116, 8, "0000000")
            putAscii(h, 124, 12, "%011o".format(size))
            putAscii(h, 136, 12, "00000000000")
            for (i in 148 until 156) h[i] = ' '.code.toByte()
            h[156] = type.code.toByte()
            putAscii(h, 157, 100, linkName)
            putAscii(h, 257, 6, "ustar")
            putAscii(h, 263, 2, "00")
            val checksum = h.sumOf { it.toInt() and 0xff }
            putAscii(h, 148, 7, "%06o".format(checksum))
            out.write(h)
        }

        private fun putAscii(buf: ByteArray, off: Int, len: Int, text: String) {
            val bytes = text.toByteArray(StandardCharsets.UTF_8)
            val n = minOf(bytes.size, len)
            System.arraycopy(bytes, 0, buf, off, n)
        }

        private fun pad(size: Int) {
            val rem = size % 512
            if (rem != 0) out.write(ByteArray(512 - rem))
        }
    }

    private fun buildTar(block: TarBuilder.() -> Unit): ByteArray =
        TarBuilder().apply(block).finish()
}
