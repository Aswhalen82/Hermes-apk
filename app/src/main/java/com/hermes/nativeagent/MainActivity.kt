package com.hermes.nativeagent

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import com.hermes.nativeagent.ui.navigation.HermesRoot
import com.hermes.nativeagent.ui.theme.HermesTheme
import com.hermes.nativeagent.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private val sharedTextState = mutableStateOf<String?>(null)
    private val sharedImageUriState = mutableStateOf<Uri?>(null)
    private val shortcutActionState = mutableStateOf<String?>(null)

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Best-effort for cron/approval notifications on Android 13+ */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { enableEdgeToEdge() }
        maybeRequestNotifications()
        runCatching { handleIncomingIntent(intent) }
        maybeAutostartLinux()

        setContent {
            val settings by viewModel.settings.collectAsState()
            androidx.compose.runtime.LaunchedEffect(settings.hideRecentsPreview) {
                runCatching {
                    if (settings.hideRecentsPreview) {
                        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
            }
            HermesTheme(
                skinPreset = settings.skinPreset,
                accentSwatch = settings.accentSwatch,
                useDynamicColor = settings.useDynamicColor
            ) {
                HermesRoot(
                    viewModel = viewModel,
                    sharedText = sharedTextState.value,
                    onSharedTextConsumed = { sharedTextState.value = null },
                    sharedImageUri = sharedImageUriState.value,
                    onSharedImageConsumed = { sharedImageUriState.value = null },
                    shortcutAction = shortcutActionState.value,
                    onShortcutConsumed = { shortcutActionState.value = null }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as? HermesApp)?.isAppInForeground = true
        com.hermes.nativeagent.core.notify.HermesNotificationHelper.cancelApprovalNotification(this)
    }

    override fun onStop() {
        (application as? HermesApp)?.isAppInForeground = false
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val type = intent.type.orEmpty()
                if (type == "text/plain") {
                    intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }?.let {
                        sharedTextState.value = it
                    }
                } else if (type.startsWith("image/")) {
                    @Suppress("DEPRECATION")
                    val uri = if (Build.VERSION.SDK_INT >= 33) {
                        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                    } else {
                        intent.getParcelableExtra(Intent.EXTRA_STREAM)
                    }
                    if (uri != null) sharedImageUriState.value = uri
                }
            }
            SHORTCUT_NEW_CHAT, SHORTCUT_LINUX, SHORTCUT_LIVE_VOICE -> {
                shortcutActionState.value = intent.action
            }
        }
    }

    private fun maybeAutostartLinux() {
        val app = application as? HermesApp ?: return
        if (app.settingsRepository.current.linuxAutostart) {
            window.decorView.post {
                runCatching {
                    val st = app.ubuntuRuntimeManager.state.value
                    if (st.hermesInstalled && !st.gatewayRunning) {
                        viewModel.startLinuxGateway()
                    }
                }
            }
        }
    }

    private fun maybeRequestNotifications() {
        runCatching {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    companion object {
        const val SHORTCUT_NEW_CHAT = "com.hermes.nativeagent.SHORTCUT_NEW_CHAT"
        const val SHORTCUT_LINUX = "com.hermes.nativeagent.SHORTCUT_LINUX"
        const val SHORTCUT_LIVE_VOICE = "com.hermes.nativeagent.SHORTCUT_LIVE_VOICE"
    }
}
