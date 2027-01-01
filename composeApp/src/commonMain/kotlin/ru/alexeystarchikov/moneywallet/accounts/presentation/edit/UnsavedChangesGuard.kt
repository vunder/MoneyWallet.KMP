package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Asks before leaving the account or group editor with unsaved changes. Shared between the editor (back) and
 * the screens next to it on wide windows (picking another account, leaving the accounts tab).
 */
class UnsavedChangesGuard {
    class Pending(val proceed: () -> Unit, val cancel: () -> Unit)

    /** Set by the editor while it has unsaved changes */
    var hasChanges: Boolean by mutableStateOf(false)

    /** An action waiting for the user to confirm discarding the changes */
    var pending: Pending? by mutableStateOf(null)
        private set

    /** Runs [action] now, or after the user confirms discarding the changes ([onCancel] otherwise) */
    fun runOrAsk(action: () -> Unit, onCancel: () -> Unit = {}) {
        if (hasChanges)
            pending = Pending(action, onCancel)
        else
            action()
    }

    fun confirm() {
        val action = pending ?: return
        reset()
        action.proceed()
    }

    fun dismiss() {
        val action = pending ?: return
        pending = null
        action.cancel()
    }

    /** Forgets the changes, e.g. when the editor closes */
    fun reset() {
        hasChanges = false
        pending = null
    }
}
