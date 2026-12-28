package com.hermes.nativeagent.core.linux

import android.system.Os
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

data class TarEntryStats(
    val files: Int,
    val directories: Int,
    val symlinks: Int,
    val hardlinks: Int,
    val skippedSpecial: Int
)

interface TarFileSystemOps {
    fun createSymlink(target: String, linkFile: File)
    fun createHardlink(existingFile: File, linkFile: File)
    fun setMode(file: File, mode: Int)
}

object DefaultTarFileSystemOps : TarFileSystemOps {
    override fun createSymlink(target: String, linkFile: File) {
        if (linkFile.exists() || isSymlink(linkFile)) linkFile.delete()
        try {
            Os.symlink(target, linkFile.absolutePath)
        } catch (_: Throwable) {
            Files.createSymbolicLink(linkFile.toPath(), java.nio.file.Paths.get(target))
        }
    }

    override fun createHardlink(existingFile: File, linkFile: File) {
        if (linkFile.exists() || isSymlink(linkFile)) linkFile.delete()
        try {
            Os.link(existingFile.absolutePath, linkFile.absolutePath)
        } catch (_: Throwable) {
            try {
                Files.createLink(linkFile.toPath(), existingFile.toPath())
            } catch (_: Throwable) {
                // Android F2FS/SELinux fallback: copy regular file content if hardlinks are forbidden
                if (existingFile.isFile) {
                    existingFile.copyTo(linkFile, overwrite = true)
                }
            }
        }
    }

    override fun setMode(file: File, mode: Int) {
        val masked = mode and 0b111_111_111 // strip setuid/setgid/sticky for non-root safety
        try {
            Os.chmod(file.absolutePath, masked)
        } catch (_: Throwable) {
            runCatching {
                val perms = PosixFilePermissions.fromString(modeToPosixString(masked))
                Files.setPosixFilePermissions(file.toPath(), perms)
            }
        }
    }

    private fun isSymlink(file: File): Boolean =
        runCatching { Files.isSymbolicLink(file.toPath()) }.getOrDefault(false)

    internal fun modeToPosixString(mode: Int): String = buildString(9) {
        val bits = intArrayOf(0x100, 0x80, 0x40, 0x20, 0x10, 0x8, 0x4, 0x2, 0x1)
        val chars = "rwxrwxrwx"
        for (i in bits.indices) append(if ((mode and bits[i]) != 0) chars[i] else '-')
    }
}

/**
 * Self-contained POSIX/USTAR/GNU/PAX `.tar.gz` extractor with SHA-256 verification and
 * path-traversal protection. Skips device nodes/FIFOs so non-root Android rootfs extraction succeeds.
 */
object TarGzExtractor {

    private const val BLOCK_SIZE = 512

    fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        BufferedInputStream(FileInputStream(file), 64 * 1024).use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun extract(
        archiveFile: File,
        destDir: File,
        expectedSha256: String? = null,
        fsOps: TarFileSystemOps = DefaultTarFileSystemOps,
        onProgress: ((String) -> Unit)? = null
    ): TarEntryStats {
        if (!expectedSha256.isNullOrBlank()) {
            onProgress?.invoke("Memverifikasi SHA-256 Ubuntu Base...")
            val actual = sha256Hex(archiveFile)
            if (!actual.equals(expectedSha256.trim(), ignoreCase = true)) {
                throw SecurityException(
                    "Checksum SHA-256 tidak cocok! Diharapkan=${expectedSha256.take(12)}..., diterima=${actual.take(12)}..."
                )
            }
        }

        destDir.mkdirs()
        val destCanonical = destDir.canonicalFile

        var files = 0
        var dirs = 0
        var symlinks = 0
        var hardlinks = 0
        var skipped = 0

        val deferredDirModes = mutableListOf<Pair<File, Int>>()

        BufferedInputStream(GZIPInputStream(BufferedInputStream(FileInputStream(archiveFile), 64 * 1024)), 64 * 1024).use { tar ->
            val header = ByteArray(BLOCK_SIZE)
            var pendingLongName: String? = null
            var pendingLongLink: String? = null
            var paxPath: String? = null
            var paxLinkPath: String? = null
            var paxSize: Long? = null

            while (true) {
                val read = readFully(tar, header)
                if (read == 0 || isZeroBlock(header)) break
                if (read < BLOCK_SIZE) throw IllegalStateException("Arsip tar terpotong")

                val rawName = readAscii(header, 0, 100)
                val prefix = readAscii(header, 345, 155)
                val ustarName = if (prefix.isNotEmpty()) "$prefix/$rawName" else rawName
                val rawLinkName = readAscii(header, 157, 100)
                val mode = parseOctal(header, 100, 8).toInt()
                val headerSize = parseOctal(header, 124, 12)
                val typeFlag = header[156].toInt().toChar()

                val size = paxSize ?: headerSize
                val effectiveName = paxPath ?: pendingLongName ?: ustarName
                val effectiveLink = paxLinkPath ?: pendingLongLink ?: rawLinkName

                when (typeFlag) {
                    'L' -> {
                        pendingLongName = readStringPayload(tar, size).trimEnd('\u0000', '\n', '\r')
                        skipPadding(tar, size)
                        continue
                    }
                    'K' -> {
                        pendingLongLink = readStringPayload(tar, size).trimEnd('\u0000', '\n', '\r')
                        skipPadding(tar, size)
                        continue
                    }
                    'x' -> {
                        val pax = parsePaxHeaders(readStringPayload(tar, size))
                        pax["path"]?.let { paxPath = it }
                        pax["linkpath"]?.let { paxLinkPath = it }
                        pax["size"]?.toLongOrNull()?.let { paxSize = it }
                        skipPadding(tar, size)
                        continue
                    }
                    'g' -> {
                        skipBytes(tar, size)
                        skipPadding(tar, size)
                        continue
                    }
                }

                // Clear per-entry overrides once consumed by a real entry
                pendingLongName = null
                pendingLongLink = null
                paxPath = null
                paxLinkPath = null
                paxSize = null

                val normalized = normalizeRelativePath(effectiveName)
                if (normalized.isEmpty()) {
                    skipBytes(tar, size)
                    skipPadding(tar, size)
                    continue
                }

                val targetFile = resolveSafeChild(destCanonical, normalized)
                when (typeFlag) {
                    '5' -> {
                        targetFile.mkdirs()
                        // Defer restrictive dir chmods (e.g. 0555) until children are extracted
                        deferredDirModes.add(targetFile to (mode or 0x1c0))
                        dirs++
                        skipBytes(tar, size)
                    }
                    '2' -> {
                        targetFile.parentFile?.mkdirs()
                        fsOps.createSymlink(effectiveLink, targetFile)
                        symlinks++
                        skipBytes(tar, size)
                    }
                    '1' -> {
                        targetFile.parentFile?.mkdirs()
                        val linkRel = normalizeRelativePath(effectiveLink)
                        val existing = resolveSafeChild(destCanonical, linkRel)
                        fsOps.createHardlink(existing, targetFile)
                        hardlinks++
                        skipBytes(tar, size)
                    }
                    '0', '\u0000', '7' -> {
                        targetFile.parentFile?.mkdirs()
                        if (targetFile.exists() || runCatching { Files.isSymbolicLink(targetFile.toPath()) }.getOrDefault(false)) {
                            targetFile.delete()
                        }
                        FileOutputStream(targetFile).use { out ->
                            copyExactly(tar, out, size)
                        }
                        fsOps.setMode(targetFile, if (mode == 0) 0b110_100_100 else mode)
                        files++
                        if (files % 500 == 0) {
                            onProgress?.invoke("Mengekstrak Ubuntu ($files file, $symlinks symlink)...")
                        }
                    }
                    else -> {
                        // Skip char devices ('3'), block devices ('4'), FIFOs ('6'), etc.
                        skipped++
                        skipBytes(tar, size)
                    }
                }
                skipPadding(tar, size)
            }
        }

        // Apply directory modes deepest-first so parent directories stay writable during extraction
        deferredDirModes.sortedByDescending { it.first.path.length }.forEach { (dir, mode) ->
            fsOps.setMode(dir, mode)
        }

        return TarEntryStats(files, dirs, symlinks, hardlinks, skipped)
    }

    internal fun normalizeRelativePath(raw: String): String {
        var s = raw.replace('\\', '/').trim()
        while (s.startsWith("./")) s = s.removePrefix("./")
        s = s.trimStart('/').trimEnd('/')
        if (s == ".") return ""
        val segments = s.split('/').filter { it.isNotEmpty() && it != "." }
        if (segments.any { it == ".." }) {
            throw SecurityException("Path traversal terdeteksi dalam arsip: $raw")
        }
        return segments.joinToString("/")
    }

    private fun resolveSafeChild(rootCanonical: File, relPath: String): File {
        val candidate = File(rootCanonical, relPath)
        // Check lexical parent path without following a final symlink target inside rootfs
        val parentCanonical = (candidate.parentFile ?: rootCanonical).canonicalFile
        val rootPath = rootCanonical.path
        if (parentCanonical.path != rootPath && !parentCanonical.path.startsWith("$rootPath${File.separator}")) {
            throw SecurityException("Target ekstraksi keluar dari rootfs: $relPath")
        }
        return File(parentCanonical, candidate.name)
    }

    private fun parsePaxHeaders(text: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        var idx = 0
        while (idx < text.length) {
            val space = text.indexOf(' ', idx)
            if (space <= idx) break
            val len = text.substring(idx, space).toIntOrNull() ?: break
            val end = (idx + len).coerceAtMost(text.length)
            val entry = text.substring(space + 1, end).trimEnd('\n')
            val eq = entry.indexOf('=')
            if (eq > 0) {
                map[entry.substring(0, eq)] = entry.substring(eq + 1)
            }
            idx += len.coerceAtLeast(1)
        }
        return map
    }

    private fun readFully(input: InputStream, buffer: ByteArray): Int {
        var total = 0
        while (total < buffer.size) {
            val n = input.read(buffer, total, buffer.size - total)
            if (n < 0) return total
            total += n
        }
        return total
    }

    private fun isZeroBlock(block: ByteArray): Boolean = block.all { it == 0.toByte() }

    private fun readAscii(buf: ByteArray, offset: Int, len: Int): String {
        var end = offset
        val max = (offset + len).coerceAtMost(buf.size)
        while (end < max && buf[end] != 0.toByte()) end++
        return String(buf, offset, end - offset, StandardCharsets.UTF_8)
    }

    private fun parseOctal(buf: ByteArray, offset: Int, len: Int): Long {
        // GNU base-256 positive size support
        if ((buf[offset].toInt() and 0x80) != 0) {
            var value = 0L
            for (i in 1 until len) value = (value shl 8) or (buf[offset + i].toLong() and 0xffL)
            return value
        }
        val raw = readAscii(buf, offset, len).trim()
        if (raw.isEmpty()) return 0L
        return raw.toLongOrNull(8) ?: 0L
    }

    private fun readStringPayload(input: InputStream, size: Long): String {
        val bytes = ByteArray(size.toInt())
        readFully(input, bytes)
        return String(bytes, StandardCharsets.UTF_8)
    }

    private fun copyExactly(input: InputStream, out: FileOutputStream, size: Long) {
        val buf = ByteArray(32 * 1024)
        var remaining = size
        while (remaining > 0) {
            val toRead = minOf(buf.size.toLong(), remaining).toInt()
            val n = input.read(buf, 0, toRead)
            if (n <= 0) throw IllegalStateException("Arsip tar berakhir sebelum data selesai dibaca")
            out.write(buf, 0, n)
            remaining -= n
        }
    }

    private fun skipBytes(input: InputStream, size: Long) {
        var remaining = size
        val buf = ByteArray(8192)
        while (remaining > 0) {
            val n = input.read(buf, 0, minOf(buf.size.toLong(), remaining).toInt())
            if (n <= 0) break
            remaining -= n
        }
    }

    private fun skipPadding(input: InputStream, size: Long) {
        val rem = (size % BLOCK_SIZE).toInt()
        if (rem != 0) skipBytes(input, (BLOCK_SIZE - rem).toLong())
    }
}
