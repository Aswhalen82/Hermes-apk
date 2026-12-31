package com.hermes.nativeagent.core.notify

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hermes.nativeagent.HermesApp
import com.hermes.nativeagent.MainActivity
import com.hermes.nativeagent.R
import com.hermes.nativeagent.data.model.ApprovalRequest

/**
 * Posts actionable inline-approval notifications (Approve / Deny right from the shade) and
 * background turn-completion alerts when the user leaves the app during a long agent run.
 */
object HermesNotificationHelper {

    const val APPROVAL_NOTIF_ID = 3001
    const val REPLY_NOTIF_ID = 3002

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun showApprovalNotification(context: Context, request: ApprovalRequest) {
        if (!canPost(context)) return
        val openIntent = PendingIntent.getActivity(
            context,
            10,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val approveIntent = PendingIntent.getBroadcast(
            context,
            11,
            Intent(context, ApprovalActionReceiver::class.java).apply {
                action = ApprovalActionReceiver.ACTION_APPROVE
                putExtra(ApprovalActionReceiver.EXTRA_REQUEST_ID, request.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val denyIntent = PendingIntent.getBroadcast(
            context,
            12,
            Intent(context, ApprovalActionReceiver::class.java).apply {
                action = ApprovalActionReceiver.ACTION_DENY
                putExtra(ApprovalActionReceiver.EXTRA_REQUEST_ID, request.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, HermesApp.CHANNEL_APPROVAL)
            .setSmallIcon(R.drawable.ic_stat_hermes)
            .setContentTitle("Izin diperlukan: ${request.toolName}")
            .setContentText(request.summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText("${request.summary}\n${request.argumentsJson.take(220)}"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(false)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Setujui", approveIntent)
            .addAction(0, "Tolak", denyIntent)
            .build()

        runCatching { NotificationManagerCompat.from(context).notify(APPROVAL_NOTIF_ID, notif) }
    }

    fun cancelApprovalNotification(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(APPROVAL_NOTIF_ID) }
    }

    fun showReplyReadyNotification(context: Context, sessionTitle: String, replyPreview: String) {
        if (!canPost(context)) return
        val clean = replyPreview
            .replace(Regex("```[\\s\\S]*?```"), "[blok kode]")
            .replace(Regex("[*`#>]"), "")
            .trim()
            .take(240)
            .ifBlank { "Balasan selesai disusun." }

        val openIntent = PendingIntent.getActivity(
            context,
            20,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, HermesApp.CHANNEL_CRON)
            .setSmallIcon(R.drawable.ic_stat_hermes)
            .setContentTitle("Hermes selesai • ${sessionTitle.take(36)}")
            .setContentText(clean)
            .setStyle(NotificationCompat.BigTextStyle().bigText(clean))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()

        runCatching { NotificationManagerCompat.from(context).notify(REPLY_NOTIF_ID, notif) }
    }
}
