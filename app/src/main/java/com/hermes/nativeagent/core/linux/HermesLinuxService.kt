package com.hermes.nativeagent.core.linux

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.hermes.nativeagent.HermesApp
import com.hermes.nativeagent.MainActivity
import com.hermes.nativeagent.R

/**
 * Foreground service keeping the embedded Ubuntu Hermes Agent gateway daemon alive in background
 * with a persistent notification and one-tap stop control.
 */
class HermesLinuxService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as? HermesApp ?: run {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_STOP) {
            runCatching { app.ubuntuRuntimeManager.stopGateway() }
            releaseWakeLock()
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            stopSelf()
            return START_NOT_STICKY
        }

        val notif = buildNotification(
            modeLabel = app.ubuntuRuntimeManager.state.value.mode.label
        )
        val fgStarted = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notif)
            }
            true
        }.getOrDefault(false)

        if (!fgStarted) {
            stopSelf()
            return START_NOT_STICKY
        }

        runCatching { acquireWakeLock() }
        runCatching { app.ubuntuRuntimeManager.startGateway() }
        return START_STICKY
    }

    override fun onDestroy() {
        releaseWakeLock()
        super.onDestroy()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hermes:ubuntu-gateway").apply {
            setReferenceCounted(false)
            // Bounded 12-hour lock prevents permanent drain if process lingers
            acquire(12L * 60L * 60L * 1000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    private fun buildNotification(modeLabel: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, HermesLinuxService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, HermesApp.CHANNEL_LINUX)
            .setSmallIcon(R.drawable.ic_stat_hermes)
            .setContentTitle("Hermes Ubuntu Gateway aktif")
            .setContentText("$modeLabel • ${UbuntuConstants.GATEWAY_HOST}:${UbuntuConstants.GATEWAY_PORT}")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Hentikan", stopIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        const val ACTION_START = "com.hermes.nativeagent.linux.START"
        const val ACTION_STOP = "com.hermes.nativeagent.linux.STOP"
        private const val NOTIFICATION_ID = 2042

        fun start(context: Context) {
            val intent = Intent(context, HermesLinuxService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, HermesLinuxService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
