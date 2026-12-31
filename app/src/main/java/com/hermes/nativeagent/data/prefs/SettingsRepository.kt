package com.hermes.nativeagent.data.prefs

import com.hermes.nativeagent.data.db.HermesDatabase
import com.hermes.nativeagent.data.model.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject

class SettingsRepository(private val db: HermesDatabase) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    val current: AppSettings get() = _settings.value

    private fun load(): AppSettings {
        val raw = runCatching { db.getKv(KEY_SETTINGS) }.getOrNull() ?: return AppSettings()
        val (decoded, repaired) = decodeSafe(raw, json)
        if (repaired) {
            runCatching { db.setKv(KEY_SETTINGS, json.encodeToString(decoded)) }
        }
        return decoded
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        runCatching { db.setKv(KEY_SETTINGS, json.encodeToString(updated)) }
    }

    companion object {
        private const val KEY_SETTINGS = "app_settings_v1"
        const val KEY_REMOTE_GATEWAY_TOKEN = "remote_gateway_token"
        const val KEY_LINUX_API_SERVER_KEY = "linux_api_server_key"

        /**
         * Upgrade-safe AppSettings decoder:
         * 1. Attempts full deserialization with ignoreUnknownKeys + coerceInputValues.
         * 2. If a legacy/corrupted/unknown field (e.g. removed enum entry or wrong type from an
         *    older release) breaks decoding, drops only offending keys one-by-one so unrelated
         *    user settings (gateway URL, models, personas, theme) are preserved cleanly.
         * Returns `(settings, wasRepaired)`.
         */
        fun decodeSafe(
            raw: String,
            json: Json = Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
                coerceInputValues = true
            }
        ): Pair<AppSettings, Boolean> {
            val strictProbe = Json(from = json) {
                ignoreUnknownKeys = true
                coerceInputValues = false
            }
            runCatching { return strictProbe.decodeFromString<AppSettings>(raw) to false }

            val obj: JsonObject = runCatching {
                json.parseToJsonElement(raw).jsonObject
            }.getOrNull() ?: return AppSettings() to true

            val sanitized = buildJsonObject {
                for ((key, value) in obj) {
                    val probe = buildJsonObject { put(key, value) }
                    val valid = runCatching {
                        strictProbe.decodeFromString<AppSettings>(probe.toString())
                    }.isSuccess
                    if (valid) put(key, value)
                }
            }
            val recovered = runCatching {
                json.decodeFromString<AppSettings>(sanitized.toString())
            }.getOrDefault(AppSettings())
            return recovered to true
        }
    }
}
