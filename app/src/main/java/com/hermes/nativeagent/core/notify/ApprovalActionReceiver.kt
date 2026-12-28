package com.hermes.nativeagent.core.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hermes.nativeagent.HermesApp
import com.hermes.nativeagent.core.tools.ApprovalDecision

/**
 * Handles inline Approve/Deny notification buttons without opening the app UI.
 */
class ApprovalActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? HermesApp ?: return
        val pendingId = app.approvalGate.pendingRequest.value?.id
        val extraId = intent.getStringExtra(EXTRA_REQUEST_ID)
        if (pendingId != null && extraId != null && pendingId != extraId) {
            HermesNotificationHelper.cancelApprovalNotification(context)
            return
        }
        when (intent.action) {
            ACTION_APPROVE -> app.approvalGate.resolve(ApprovalDecision.APPROVE_ONCE)
            ACTION_DENY -> app.approvalGate.resolve(ApprovalDecision.DENY)
        }
        HermesNotificationHelper.cancelApprovalNotification(context)
    }

    companion object {
        const val ACTION_APPROVE = "com.hermes.nativeagent.approval.APPROVE"
        const val ACTION_DENY = "com.hermes.nativeagent.approval.DENY"
        const val EXTRA_REQUEST_ID = "request_id"
    }
}
