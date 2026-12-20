package ru.alexeystarchikov.moneywallet.whatsNew.domain

import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WhatsNewGateUnitTest {
    private fun canShow(
        locked: Boolean = false,
        mainScreenOnTop: Boolean = true,
        otherDialogOpen: Boolean = false,
        openedForAction: Boolean = false
    ) = canShowWhatsNew(locked, mainScreenOnTop, otherDialogOpen, openedForAction)

    @Test
    fun `shown on the unlocked main screen`() = assertTrue(canShow())

    @Test
    fun `waits for the app to be unlocked`() = assertFalse(canShow(locked = true))

    @Test
    fun `waits for the main screen`() = assertFalse(canShow(mainScreenOnTop = false))

    @Test
    fun `waits for another dialog to close`() = assertFalse(canShow(otherDialogOpen = true))

    @Test
    fun `not shown when the app was opened for an action`() = assertFalse(canShow(openedForAction = true))

    @Test
    fun `normal launch is not an action`() = assertFalse(isOpenedForAction(listOf(MainRoutes.Main())))

    @Test
    fun `launch by the QR scan shortcut is an action although it opens the main screen`() =
        assertTrue(isOpenedForAction(listOf(MainRoutes.Main()), launchUri = "SCAN_QR_CODE"))

    @Test
    fun `launch with a screen on top or with a tab is an action`() {
        assertTrue(isOpenedForAction(listOf(MainRoutes.Main(), MainRoutes.Calendar)))
        assertTrue(isOpenedForAction(listOf(MainRoutes.Main(tab = "schedule"))))
    }
}
