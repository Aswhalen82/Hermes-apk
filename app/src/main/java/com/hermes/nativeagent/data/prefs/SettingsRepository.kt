package com.hermes.nativeagent.data.prefs

import com.hermes.nativeagent.data.db.HermesDatabase
import com.hermes.nativeagent.data.model.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SettingsRepository(private val db: HermesDatabase) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    val current: AppSettings get() = _settings.value

    private fun load(): AppSettings {
        val raw = db.getKv(KEY_SETTINGS) ?: return AppSettings()
        return runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        db.setKv(KEY_SETTINGS, json.encodeToString(updated))
    }

    companion object {
        private const val KEY_SETTINGS = "app_settings_v1"
        const val KEY_REMOTE_GATEWAY_TOKEN = "remote_gateway_token"
        const val KEY_LINUX_API_SERVER_KEY = "linux_api_server_key"
    }
}
