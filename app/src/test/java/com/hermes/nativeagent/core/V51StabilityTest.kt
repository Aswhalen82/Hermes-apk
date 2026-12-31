package com.hermes.nativeagent.core

import com.hermes.nativeagent.HermesApp
import com.hermes.nativeagent.core.desktop.LibraryExtractor
import com.hermes.nativeagent.core.skills.OfficialSkillCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class V51StabilityTest {

    @Test
    fun officialSkillCatalogFeaturedHasUniqueCompositeKeys() {
        val keys = OfficialSkillCatalog.featured.map { "${it.category}/${it.slug}" }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun libraryExtractorUsesCollisionFreeFileIds() {
        val dir = Files.createTempDirectory("hermes_lib_v51").toFile()
        try {
            val a = File(dir, "Aa.txt").apply { writeText("hello a") }
            val b = File(dir, "BB.txt").apply { writeText("hello b") }
            assertEquals("Aa".hashCode(), "BB".hashCode())
            val items = LibraryExtractor.extractFromWorkspace(dir)
            val ids = items.map { it.id }
            assertEquals(2, ids.size)
            assertEquals(ids.size, ids.toSet().size)
            assertTrue(ids.contains("file_${a.name}"))
            assertTrue(ids.contains("file_${b.name}"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun formatCrashReportIncludesMetadataAndTruncatesSafely() {
        val huge = IllegalStateException("X".repeat(20_000))
        val report = HermesApp.formatCrashReport(
            versionName = "5.1.0",
            versionCode = 11,
            sdkInt = 35,
            device = "TestPhone X",
            threadName = "main",
            throwable = huge,
            timestampMs = 1735689600000L
        )
        assertTrue(report.contains("Hermes Native v5.1.0 (11)"))
        assertTrue(report.contains("TestPhone X"))
        assertTrue(report.contains("Android SDK 35"))
        assertTrue(report.contains("Thread: main"))
        assertTrue(report.contains("IllegalStateException"))
        assertTrue(report.length <= HermesApp.MAX_CRASH_LOG_CHARS)
    }

    @Test
    fun proguardRulesKeepSerializedModelsEnumsAndComponents() {
        val candidates = listOf(File("proguard-rules.pro"), File("app/proguard-rules.pro"))
        val file = candidates.firstOrNull { it.exists() }
            ?: error("proguard-rules.pro not found from ${File(".").absolutePath}")
        val text = file.readText()
        assertTrue(text.contains("com.hermes.nativeagent.data.model.**"))
        assertTrue(text.contains("keepclassmembers enum com.hermes.nativeagent.**"))
        assertTrue(text.contains("com.hermes.nativeagent.core.linux.HermesLinuxService"))
        assertTrue(text.contains("com.hermes.nativeagent.core.cron.CronWorker"))
        assertTrue(text.contains("com.hermes.nativeagent.core.notify.ApprovalActionReceiver"))
        assertTrue(text.contains("com.hermes.nativeagent.CrashReportActivity"))
        val manifest = listOf(File("src/main/AndroidManifest.xml"), File("app/src/main/AndroidManifest.xml"))
            .firstOrNull { it.exists() }?.readText().orEmpty()
        assertTrue(manifest.contains("CrashReportActivity"))
        assertTrue(manifest.contains("android:process=\":crash\""))
        assertFalse(text.isBlank())
    }

    @Test
    fun noClassPropertiesDeclaredAfterInitBlockInMainSources() {
        val srcRoot = listOf(File("src/main/java"), File("app/src/main/java"))
            .firstOrNull { it.exists() }
            ?: error("src/main/java not found from ${File(".").absolutePath}")
        val initRegex = Regex("^    init\\s*\\{")
        val fieldRegex = Regex("^    (private |public |internal )?(val|var) \\w+.*=")
        val violations = mutableListOf<String>()
        srcRoot.walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { file ->
            var initLine: Int? = null
            file.readLines().forEachIndexed { idx, line ->
                val lineNo = idx + 1
                if (initLine == null && initRegex.containsMatchIn(line)) {
                    initLine = lineNo
                } else if (initLine != null && fieldRegex.containsMatchIn(line)) {
                    violations += "${file.name}: init@$initLine, field@$lineNo -> ${line.trim()}"
                }
            }
        }
        assertTrue("Properties declared after init{}: $violations", violations.isEmpty())
    }
}
