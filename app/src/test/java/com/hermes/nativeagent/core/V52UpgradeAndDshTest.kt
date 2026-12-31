package com.hermes.nativeagent.core

import com.hermes.nativeagent.core.linux.UbuntuRuntimeManager
import com.hermes.nativeagent.data.model.AssistantReplyStyle
import com.hermes.nativeagent.data.model.SkinPreset
import com.hermes.nativeagent.data.prefs.SettingsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V52UpgradeAndDshTest {

    @Test
    fun settingsDecodeSafeMigratesAuthenticV4JsonWithoutCrashing() {
        val v4Json = """
            {
              "agentMode": "REMOTE_GATEWAY",
              "approvalPolicy": "ASK_ALL",
              "maxAgentSteps": 16,
              "remoteGatewayUrl": "http://192.168.1.10:8642/v1",
              "remoteGatewayModel": "hermes-agent",
              "skinPreset": "NOUS_DARK",
              "accentSwatch": "NOUS",
              "starredModels": ["openai/gpt-4o"],
              "recentModels": ["anthropic/claude-3-7-sonnet"],
              "showStatusBar": true
            }
        """.trimIndent()
        val (settings, repaired) = SettingsRepository.decodeSafe(v4Json)
        assertFalse(repaired)
        assertEquals(SkinPreset.NOUS_DARK, settings.skinPreset)
        assertEquals("http://192.168.1.10:8642/v1", settings.remoteGatewayUrl)
        assertEquals(16, settings.maxAgentSteps)
        assertTrue(settings.starredModels.contains("openai/gpt-4o"))
        assertTrue(settings.collapseStepsWhenDone)
        assertEquals(AssistantReplyStyle.PLAIN, settings.replyStyle)
        assertFalse(settings.simpleMode)
        assertFalse(settings.hideRecentsPreview)
    }

    @Test
    fun settingsDecodeSafeRecoversValidFieldsWhenOneLegacyEnumIsCorrupted() {
        val brokenJson = """
            {
              "remoteGatewayUrl": "http://10.0.0.5:8642/v1",
              "skinPreset": "REMOVED_THEME_FROM_OLD_BUILD",
              "replyStyle": "NON_EXISTENT",
              "maxAgentSteps": 18,
              "simpleMode": true
            }
        """.trimIndent()
        val (settings, repaired) = SettingsRepository.decodeSafe(brokenJson)
        assertTrue(repaired)
        assertEquals("http://10.0.0.5:8642/v1", settings.remoteGatewayUrl)
        assertEquals(18, settings.maxAgentSteps)
        assertTrue(settings.simpleMode)
        assertEquals(SkinPreset.SLATE_TEAL, settings.skinPreset)
        assertEquals(AssistantReplyStyle.PLAIN, settings.replyStyle)
    }

    @Test
    fun settingsDecodeSafeHandlesCompletelyCorruptedPayload() {
        val (settings, repaired) = SettingsRepository.decodeSafe("{not-valid-json")
        assertTrue(repaired)
        assertEquals(128_000, settings.contextWindowLimit)
    }

    @Test
    fun sanitizeHttpProxyValidatesSchemesAndRejectsCredentials() {
        assertEquals("http://127.0.0.1:7890", UbuntuRuntimeManager.sanitizeHttpProxy("http://127.0.0.1:7890/"))
        assertEquals("https://proxy.example.com:8443", UbuntuRuntimeManager.sanitizeHttpProxy("  https://proxy.example.com:8443  "))
        assertEquals("", UbuntuRuntimeManager.sanitizeHttpProxy("http://user:pass@127.0.0.1:7890"))
        assertEquals("", UbuntuRuntimeManager.sanitizeHttpProxy("socks5://127.0.0.1:1080"))
        assertEquals("", UbuntuRuntimeManager.sanitizeHttpProxy("http://bad host:8080"))
        assertEquals("", UbuntuRuntimeManager.sanitizeHttpProxy("http://127.0.0.1:0"))
        assertEquals("", UbuntuRuntimeManager.sanitizeHttpProxy(""))
    }
}
