package ru.alexeystarchikov.moneywallet.whatsNew.domain

import androidx.navigation3.runtime.NavKey
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes

/** Whether the What's new dialog may be on screen, apart from other startup dialogs (see StartupDialogs). */
fun canShowWhatsNew(
    locked: Boolean,
    mainScreenOnTop: Boolean,
    openedForAction: Boolean
): Boolean = !locked && mainScreenOnTop && !openedForAction

/**
 * Whether the app was started by a widget, notification or shortcut rather than normally.
 *
 * @param launchUri data of the Android launch intent; not every one opens a screen (QR scan shortcut)
 */
fun isOpenedForAction(initialBackStack: List<NavKey>, launchUri: String? = null): Boolean =
    !launchUri.isNullOrBlank() || initialBackStack.singleOrNull() != MainRoutes.Main()
