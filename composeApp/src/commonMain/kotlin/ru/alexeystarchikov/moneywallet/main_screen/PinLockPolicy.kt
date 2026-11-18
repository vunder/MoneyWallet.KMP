package ru.alexeystarchikov.moneywallet.main_screen

import androidx.lifecycle.Lifecycle

/**
 * Decides when the PIN screen has to cover the app again.
 *
 * The app is locked only when it comes back from background (ON_STOP → ON_START),
 * so a pause without leaving the screen, e.g. the FaceID prompt on iOS, does not lock it.
 */
internal class PinLockPolicy {
    private var inBackground = false

    fun shouldLock(event: Lifecycle.Event, lockInBackground: Boolean, locked: Boolean): Boolean {
        when (event) {
            Lifecycle.Event.ON_STOP -> inBackground = true
            Lifecycle.Event.ON_START -> {
                val returned = inBackground
                inBackground = false
                return returned && lockInBackground && !locked
            }

            else -> Unit
        }
        return false
    }
}
