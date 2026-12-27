package com.hermes.nativeagent.core.skills

import com.hermes.nativeagent.data.model.SkillDoc
import java.io.File

/**
 * Hermes-compatible SKILL.md registry stored under app-private files/hermes/skills/.
 * Supports YAML frontmatter (name, description, tags) and self-learning creation by the agent.
 */
class SkillManager(private val skillsDir: File) {

    init {
        if (!skillsDir.exists()) skillsDir.mkdirs()
        ensureBuiltIns()
    }

    private fun ensureBuiltIns() {
        BUILT_IN_SKILLS.forEach { skill ->
            val target = File(skillsDir, "${skill.slug}.md")
            if (!target.exists()) {
                target.writeText(formatSkillMarkdown(skill.name, skill.description, skill.tags, skill.body))
            }
        }
    }

    fun listSkills(): List<SkillDoc> {
        val builtInSlugs = BUILT_IN_SKILLS.map { it.slug }.toSet()
        return skillsDir.listFiles { f -> f.isFile && f.extension.equals("md", ignoreCase = true) }
            .orEmpty()
            .map { file ->
                parseSkillFile(
                    slug = file.nameWithoutExtension,
                    raw = file.readText(),
                    updatedAt = file.lastModified(),
                    isBuiltIn = file.nameWithoutExtension in builtInSlugs
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun getSkill(slugOrName: String): SkillDoc? {
        val needle = slugify(slugOrName)
        return listSkills().firstOrNull {
            it.slug == needle || it.name.equals(slugOrName.trim(), ignoreCase = true)
        }
    }

    fun saveSkill(name: String, description: String, tags: List<String>, body: String): SkillDoc {
        val slug = slugify(name).ifBlank { throw IllegalArgumentException("Nama skill tidak boleh kosong.") }
        val file = File(skillsDir, "$slug.md")
        file.writeText(formatSkillMarkdown(name.trim(), description.trim(), tags, body.trim()))
        return parseSkillFile(slug, file.readText(), file.lastModified(), isBuiltIn = false)
    }

    fun deleteSkill(slug: String): Boolean {
        val file = File(skillsDir, "${slugify(slug)}.md")
        return file.exists() && file.delete()
    }

    fun buildIndexSummary(): String {
        val skills = listSkills()
        if (skills.isEmpty()) return "(belum ada skill)"
        return skills.joinToString("\n") { "- `${it.slug}` — ${it.name}: ${it.description}" }
    }

    companion object {
        fun slugify(input: String): String = input.trim().lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(48)

        fun formatSkillMarkdown(
            name: String,
            description: String,
            tags: List<String>,
            body: String
        ): String {
            val tagLine = tags.map { it.trim() }.filter { it.isNotBlank() }.joinToString(", ")
            return buildString {
                appendLine("---")
                appendLine("name: $name")
                appendLine("description: $description")
                if (tagLine.isNotEmpty()) appendLine("tags: [$tagLine]")
                appendLine("---")
                appendLine()
                append(body.trim())
                appendLine()
            }
        }

        fun parseSkillFile(
            slug: String,
            raw: String,
            updatedAt: Long,
            isBuiltIn: Boolean = false
        ): SkillDoc {
            val normalized = raw.replace("\r\n", "\n")
            if (normalized.startsWith("---\n")) {
                val endIdx = normalized.indexOf("\n---\n", startIndex = 4)
                if (endIdx > 0) {
                    val frontmatter = normalized.substring(4, endIdx)
                    val body = normalized.substring(endIdx + 5).trim()
                    var name = slug
                    var description = ""
                    var tags = emptyList<String>()

                    frontmatter.lines().forEach { line ->
                        val sep = line.indexOf(':')
                        if (sep <= 0) return@forEach
                        val k = line.substring(0, sep).trim().lowercase()
                        val v = line.substring(sep + 1).trim().trim('"', '\'')
                        when (k) {
                            "name" -> if (v.isNotBlank()) name = v
                            "description" -> description = v
                            "tags" -> tags = v.trim('[', ']')
                                .split(',')
                                .map { it.trim().trim('"', '\'') }
                                .filter { it.isNotBlank() }
                        }
                    }
                    return SkillDoc(slug, name, description, tags, body, updatedAt, isBuiltIn)
                }
            }
            return SkillDoc(
                slug = slug,
                name = slug.replace('-', ' ').replaceFirstChar { it.uppercase() },
                description = normalized.lines().firstOrNull { it.isNotBlank() }?.take(80).orEmpty(),
                tags = emptyList(),
                body = normalized.trim(),
                updatedAt = updatedAt,
                isBuiltIn = isBuiltIn
            )
        }

        val BUILT_IN_SKILLS = listOf(
            SkillDoc(
                slug = "device-audit",
                name = "Audit Perangkat",
                description = "Cek kesehatan baterai, penyimpanan, RAM, dan jaringan Android secara ringkas",
                tags = listOf("android", "system"),
                body = """
                    1. Panggil tool `device_info` untuk mengumpulkan status baterai, RAM, penyimpanan, dan jaringan.
                    2. Sajikan ringkasan padat dalam bentuk tabel atau bullet point.
                    3. Jika penyimpanan bebas < 15% atau baterai < 20%, beri rekomendasi tindakan praktis.
                """.trimIndent(),
                updatedAt = 0L,
                isBuiltIn = true
            ),
            SkillDoc(
                slug = "web-research",
                name = "Riset Web Ringkas",
                description = "Cari sumber terbaru lewat DuckDuckGo lalu verifikasi halaman utama sebelum menyimpulkan",
                tags = listOf("research", "web"),
                body = """
                    1. Mulai dengan `web_search` menggunakan 1–2 kueri spesifik.
                    2. Jika hasil snippet belum cukup, buka 1–2 URL paling relevan dengan `web_fetch`.
                    3. Rangkum jawaban dengan tegas dan sertakan tautan sumber asli.
                """.trimIndent(),
                updatedAt = 0L,
                isBuiltIn = true
            ),
            SkillDoc(
                slug = "self-learn-skill",
                name = "Buat Skill Baru",
                description = "Ubah alur kerja yang berhasil menjadi SKILL.md reusable agar bisa dipakai ulang",
                tags = listOf("hermes", "meta"),
                body = """
                    1. Identifikasi langkah-langkah berulang yang terbukti berhasil dalam sesi ini.
                    2. Tulis instruksi singkat, jelas, dan menyebut nama tool yang dipakai.
                    3. Simpan lewat tool `skill_save` agar muncul di menu `/` dan tab Kapabilitas.
                """.trimIndent(),
                updatedAt = 0L,
                isBuiltIn = true
            )
        )
    }
}
