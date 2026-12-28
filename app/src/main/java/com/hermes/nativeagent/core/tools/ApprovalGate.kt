package com.hermes.nativeagent.core.tools

import com.hermes.nativeagent.data.model.ApprovalPolicy
import com.hermes.nativeagent.data.model.ApprovalRequest
import com.hermes.nativeagent.data.model.RiskLevel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class ApprovalDecision {
    APPROVE_ONCE,
    ALLOW_SAFE_SESSION,
    DENY
}

/**
 * Policy-aware human-in-the-loop gate. Dangerous/root actions always suspend until the user
 * approves or denies via inline chat card.
 */
class ApprovalGate(
    private val policySupplier: () -> ApprovalPolicy,
    private val autoDenyInteractive: Boolean = false,
    private val onApprovalRequested: ((ApprovalRequest) -> Unit)? = null,
    private val onApprovalCleared: (() -> Unit)? = null
) {
    private val _pending = MutableStateFlow<ApprovalRequest?>(null)
    val pendingRequest: StateFlow<ApprovalRequest?> = _pending.asStateFlow()

    @Volatile
    private var activeDeferred: CompletableDeferred<ApprovalDecision>? = null

    @Volatile
    private var sessionAutoSafe: Boolean = false

    fun requiresApproval(riskLevel: RiskLevel, isRootOnly: Boolean): Boolean {
        if (isRootOnly) return true // Root (`su`) always requires explicit confirmation.
        return when (policySupplier()) {
            ApprovalPolicy.ASK_ALL -> true
            ApprovalPolicy.AUTO_SAFE -> {
                if (riskLevel == RiskLevel.SAFE) false else !sessionAutoSafe || riskLevel == RiskLevel.DANGEROUS
            }
            ApprovalPolicy.FULL_AUTO -> false
        }
    }

    suspend fun requestApproval(
        toolName: String,
        summary: String,
        argumentsJson: String,
        riskLevel: RiskLevel,
        isRootOnly: Boolean
    ): Boolean {
        if (!requiresApproval(riskLevel, isRootOnly)) return true
        if (autoDenyInteractive) return false

        val deferred = CompletableDeferred<ApprovalDecision>()
        activeDeferred = deferred
        val req = ApprovalRequest(
            id = UUID.randomUUID().toString(),
            toolName = toolName,
            summary = summary,
            argumentsJson = argumentsJson,
            riskLevel = riskLevel
        )
        _pending.value = req
        onApprovalRequested?.invoke(req)
        return try {
            when (deferred.await()) {
                ApprovalDecision.APPROVE_ONCE -> true
                ApprovalDecision.ALLOW_SAFE_SESSION -> {
                    sessionAutoSafe = true
                    true
                }
                ApprovalDecision.DENY -> false
            }
        } finally {
            activeDeferred = null
            _pending.value = null
            onApprovalCleared?.invoke()
        }
    }

    fun resolve(decision: ApprovalDecision) {
        activeDeferred?.complete(decision)
    }

    fun cancelPending() {
        activeDeferred?.complete(ApprovalDecision.DENY)
        activeDeferred = null
        _pending.value = null
    }

    fun resetSessionOverrides() {
        sessionAutoSafe = false
    }
}
