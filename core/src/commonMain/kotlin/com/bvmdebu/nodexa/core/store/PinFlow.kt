package com.bvmdebu.nodexa.core.store

/**
 * Which flow the PIN keypad is collecting for.
 */
enum class PinDialogMode { CHANGE_OLD, CHANGE_NEW }

/** Result of one off-main PIN step. */
sealed interface PinOutcome {
    /** Ask for a second entry (confirm) or the next value in the flow. */
    data class NeedConfirm(val nextFirst: String?, val prompt: String, val old: String? = null) : PinOutcome

    data class Done(val enableLock: Boolean = false, val disableLock: Boolean = false) : PinOutcome

    data class Failed(val message: String) : PinOutcome
}

/**
 * Pure decision logic for one PIN dialogue step, so the UI layer is a thin
 * dispatcher and the whole state machine is unit-tested. The slow crypto calls
 * run inside [runPinStep] and must therefore be invoked off the main thread.
 */
fun runPinStep(
    mode: PinDialogMode,
    value: String,
    first: String?,
    old: String?,
    security: SecureStorage,
): PinOutcome = when (mode) {
    PinDialogMode.CHANGE_OLD -> if (security.verifyPin(value)) {
        PinOutcome.NeedConfirm(nextFirst = null, prompt = "Enter your new PIN", old = value)
    } else {
        PinOutcome.Failed("Incorrect PIN")
    }
    PinDialogMode.CHANGE_NEW -> when {
        first == null -> PinOutcome.NeedConfirm(
            nextFirst = value,
            prompt = "Re-enter the new PIN to confirm",
            old = old,
        )
        first == value -> if (old != null && security.changePin(old, value)) {
            PinOutcome.Done(enableLock = true)
        } else {
            PinOutcome.Failed("Could not change the PIN")
        }
        else -> PinOutcome.Failed("PINs do not match")
    }
}