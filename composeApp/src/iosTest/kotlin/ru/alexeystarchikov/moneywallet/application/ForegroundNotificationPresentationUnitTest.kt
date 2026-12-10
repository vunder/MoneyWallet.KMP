package ru.alexeystarchikov.moneywallet.application

import kotlin.test.Test
import kotlin.test.assertEquals

class ForegroundNotificationPresentationUnitTest {
    private val alert = ForegroundPresentation(banner = true, list = true, sound = true)
    private val listOnly = ForegroundPresentation(banner = false, list = true, sound = false)
    private val bannerOnly = ForegroundPresentation(banner = true, list = false, sound = false)

    @Test
    fun backupResultIsShownWithSoundAndKeptInList() {
        assertEquals(alert, ForegroundNotificationPresentation.resolve("database-backup", null))
    }

    @Test
    fun silentBackupNotificationGoesToListOnly() {
        assertEquals(
            listOnly,
            ForegroundNotificationPresentation.resolve(
                "database-backup",
                ForegroundNotificationPresentation.SILENT
            )
        )
    }

    @Test
    fun scheduleAndMaintenanceKeepBanner() {
        assertEquals(bannerOnly, ForegroundNotificationPresentation.resolve("schedule", null))
        assertEquals(bannerOnly, ForegroundNotificationPresentation.resolve("database-maintenance", null))
    }

    @Test
    fun unknownThreadGoesToListOnly() {
        assertEquals(listOnly, ForegroundNotificationPresentation.resolve("", null))
    }

    @Test
    fun silentWinsForAnyThread() {
        assertEquals(
            listOnly,
            ForegroundNotificationPresentation.resolve("schedule", ForegroundNotificationPresentation.SILENT)
        )
    }
}
