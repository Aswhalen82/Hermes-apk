package com.hermes.nativeagent.core.skills

import com.hermes.nativeagent.data.model.OfficialSkillEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Curated + live GitHub Skill Hub catalog pointing to real `SKILL.md` files inside
 * `NousResearch/hermes-agent/skills/`.
 */
object OfficialSkillCatalog {

    private val RAW_BASE = "https://raw.githubusercontent.com/NousResearch/hermes-agent/main/"
    private val TREE_URL = "https://api.github.com/repos/NousResearch/hermes-agent/git/trees/HEAD?recursive=1"
    private val json = Json { ignoreUnknownKeys = true }

    val featured: List<OfficialSkillEntry> = listOf(
        OfficialSkillEntry("systematic-debugging", "systematic-debugging", "software-development", "Pendekatan debugging akar masalah terstruktur sebelum mengubah kode.", "skills/software-development/systematic-debugging/SKILL.md"),
        OfficialSkillEntry("test-driven-development", "test-driven-development", "software-development", "Alur TDD: tulis tes gagal dulu, implementasi minimal, lalu refactor.", "skills/software-development/test-driven-development/SKILL.md"),
        OfficialSkillEntry("codebase-inspection", "codebase-inspection", "software-development", "Inspeksi struktur repositori, arsitektur, dan titik masuk utama secara efisien.", "skills/software-development/codebase-inspection/SKILL.md"),
        OfficialSkillEntry("simplify-code", "simplify-code", "software-development", "Sederhanakan kode kompleks tanpa mengubah perilaku yang diharapkan.", "skills/software-development/simplify-code/SKILL.md"),
        OfficialSkillEntry("requesting-code-review", "requesting-code-review", "software-development", "Checklist review diff, keamanan, edge-case, dan kualitas kode.", "skills/software-development/requesting-code-review/SKILL.md"),
        OfficialSkillEntry("sdlc-review", "sdlc-review", "devops", "Review siklus rilis, CI/CD, dan kesiapan produksi.", "skills/devops/sdlc-review/SKILL.md"),
        OfficialSkillEntry("grounded-citations", "grounded-citations", "research", "Sajikan riset dengan sitasi faktual yang terverifikasi sumbernya.", "skills/research/grounded-citations/SKILL.md"),
        OfficialSkillEntry("arxiv", "arxiv", "research", "Cari, ringkas, dan bandingkan paper ilmiah dari arXiv.", "skills/research/arxiv/SKILL.md"),
        OfficialSkillEntry("document-to-action-items", "document-to-action-items", "productivity", "Ekstrak daftar tugas konkret, pemilik, dan tenggat dari dokumen.", "skills/productivity/document-to-action-items/SKILL.md"),
        OfficialSkillEntry("weekly-review-planning", "weekly-review-planning", "productivity", "Susun evaluasi mingguan dan prioritas minggu berikutnya.", "skills/productivity/weekly-review-planning/SKILL.md"),
        OfficialSkillEntry("humanizer", "humanizer", "creative", "Haluskan tulisan AI agar terasa natural, ringkas, dan manusiawi.", "skills/creative/humanizer/SKILL.md"),
        OfficialSkillEntry("architecture-diagram", "architecture-diagram", "creative", "Buat diagram arsitektur sistem bersih dalam format Mermaid/ASCII.", "skills/creative/architecture-diagram/SKILL.md"),
        OfficialSkillEntry("obsidian", "obsidian", "note-taking", "Kelola catatan Markdown terstruktur dan tautan antar halaman.", "skills/note-taking/obsidian/SKILL.md"),
        OfficialSkillEntry("pdf", "pdf", "productivity", "Panduan ekstraksi, peringkasan, dan analisis dokumen PDF.", "skills/productivity/pdf/SKILL.md")
    )

    suspend fun fetchLiveIndex(client: OkHttpClient): Result<List<OfficialSkillEntry>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url(TREE_URL)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "HermesNativeAndroid/5.1")
                    .build()
                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) error("HTTP ${res.code} dari GitHub index")
                    val root = json.parseToJsonElement(res.body?.string().orEmpty()).jsonObject
                    val tree = root["tree"]?.jsonArray ?: return@use featured
                    val bySlug = featured.associateBy { it.slug }
                    val parsed = tree.mapNotNull { el ->
                        val path = el.jsonObject["path"]?.jsonPrimitive?.content ?: return@mapNotNull null
                        if (!path.startsWith("skills/") || !path.endsWith("/SKILL.md")) return@mapNotNull null
                        val parts = path.split('/')
                        if (parts.size < 4) return@mapNotNull null
                        val category = parts[1]
                        val slug = parts[2]
                        bySlug[slug] ?: OfficialSkillEntry(
                            slug = slug,
                            name = slug,
                            category = category,
                            description = "Skill resmi NousResearch ($category) dari GitHub.",
                            rawPath = path,
                            source = "official"
                        )
                    }.distinctBy { "${it.category}/${it.slug}" }.sortedBy { it.slug }
                    if (parsed.isEmpty()) featured else parsed
                }
            }
        }

    fun rawUrlFor(entry: OfficialSkillEntry): String = RAW_BASE + entry.rawPath.trimStart('/')
}
