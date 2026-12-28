package com.hermes.nativeagent.core.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI

data class ReleaseUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val hasUpdate: Boolean,
    val releasePageUrl: String,
    val apkDownloadUrl: String? = null,
    val summary: String = ""
)

/**
 * Checks GitHub Releases for newer versions using a strict GitHub host allowlist for all links.
 */
class UpdateChecker(private val httpClient: OkHttpClient) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkLatest(currentVersion: String): Result<ReleaseUpdateInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url(LATEST_API_URL)
                    .header("Accept", "application/vnd.github+json")
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) error("HTTP ${res.code} dari GitHub Releases")
                    val raw = res.body?.string().orEmpty()
                    parseReleaseJson(currentVersion, raw)
                }
            }
        }

    internal fun parseReleaseJson(currentVersion: String, rawJson: String): ReleaseUpdateInfo {
        val obj = json.parseToJsonElement(rawJson).jsonObject
        val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val latest = normalizeVersion(tag)
        val htmlUrl = obj["html_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
            .takeIf { isTrustedGithubUrl(it) }
            ?: RELEASES_FALLBACK_URL
        val apkUrl = obj["assets"]?.jsonArray
            ?.mapNotNull { it.jsonObject }
            ?.firstOrNull {
                val name = it["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                name.endsWith(".apk", ignoreCase = true)
            }
            ?.get("browser_download_url")?.jsonPrimitive?.contentOrNull
            ?.takeIf { isTrustedGithubUrl(it) }
        val bodyPreview = obj["body"]?.jsonPrimitive?.contentOrNull.orEmpty().trim().take(240)

        return ReleaseUpdateInfo(
            currentVersion = normalizeVersion(currentVersion),
            latestVersion = latest,
            hasUpdate = isNewerVersion(currentVersion, latest),
            releasePageUrl = htmlUrl,
            apkDownloadUrl = apkUrl,
            summary = bodyPreview
        )
    }

    companion object {
        private const val LATEST_API_URL =
            "https://api.github.com/repos/Aswhalen82/Hermes-apk/releases/latest"
        private const val RELEASES_FALLBACK_URL =
            "https://github.com/Aswhalen82/Hermes-apk/releases"

        fun normalizeVersion(raw: String): String =
            raw.trim().removePrefix("v").removePrefix("V").substringBefore('-')

        fun isNewerVersion(current: String, candidate: String): Boolean {
            val cur = normalizeVersion(current).split('.').map { it.toIntOrNull() ?: 0 }
            val lat = normalizeVersion(candidate).split('.').map { it.toIntOrNull() ?: 0 }
            val maxLen = maxOf(cur.size, lat.size)
            for (i in 0 until maxLen) {
                val c = cur.getOrElse(i) { 0 }
                val l = lat.getOrElse(i) { 0 }
                if (l > c) return true
                if (l < c) return false
            }
            return false
        }

        fun isTrustedGithubUrl(rawUrl: String): Boolean {
            val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
            if (!uri.scheme.equals("https", ignoreCase = true)) return false
            val host = uri.host?.lowercase() ?: return false
            return host == "github.com" || host.endsWith(".githubusercontent.com")
        }
    }
}
