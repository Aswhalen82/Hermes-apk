package com.hermes.nativeagent.core.desktop

import com.hermes.nativeagent.data.model.BusySubmitMode

enum class ComposerBusyAction {
    INTERRUPT,
    STEER,
    QUEUE,
    STOP
}

data class BusySubmitInputs(
    val busy: Boolean,
    val hasPayload: Boolean,
    val mode: BusySubmitMode,
    val attachmentCount: Int = 0,
    val blockingPrompt: Boolean = false,
    val canSteerCurrentEngine: Boolean = true,
    val isSlashCommand: Boolean = false
)

data class BusySubmitState(
    val action: ComposerBusyAction,
    val canSteer: Boolean,
    val canSubmit: Boolean
)

/**
 * Mirrors upstream Hermes Desktop `busy-submit-state.ts` routing rules:
 * steer only mid-turn for plain text on local ReAct engine without blocking approvals/images.
 */
object BusySubmitResolver {
    fun derive(inputs: BusySubmitInputs): BusySubmitState {
        val canSteer = inputs.busy &&
            inputs.hasPayload &&
            !inputs.blockingPrompt &&
            inputs.canSteerCurrentEngine &&
            inputs.attachmentCount == 0 &&
            !inputs.isSlashCommand

        if (!inputs.busy) {
            return BusySubmitState(
                action = ComposerBusyAction.QUEUE, // unused when idle; UI renders Send
                canSteer = false,
                canSubmit = inputs.hasPayload
            )
        }

        if (!inputs.hasPayload) {
            return BusySubmitState(
                action = ComposerBusyAction.STOP,
                canSteer = false,
                canSubmit = true
            )
        }

        val action = when (inputs.mode) {
            BusySubmitMode.STEER -> if (canSteer) ComposerBusyAction.STEER else ComposerBusyAction.QUEUE
            BusySubmitMode.QUEUE -> ComposerBusyAction.QUEUE
            BusySubmitMode.INTERRUPT -> if (inputs.blockingPrompt) ComposerBusyAction.QUEUE else ComposerBusyAction.INTERRUPT
        }
        return BusySubmitState(
            action = action,
            canSteer = canSteer,
            canSubmit = true
        )
    }
}
