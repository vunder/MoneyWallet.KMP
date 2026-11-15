package ru.alexeystarchikov.moneywallet.preferences.domain

import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinEnterMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PrefsRoutesTest {
    @Test
    fun `pin enter route keeps mode`() {
        PinEnterMode.entries.forEach { mode ->
            val route = PrefsRoutes.SecurityPinEnter(mode)

            assertEquals(mode.name, route.mode)
            assertEquals(mode, route.pinEnterMode)
        }
    }

    @Test
    fun `optional arguments default to null`() {
        assertNull(PrefsRoutes.Transactions().scrollTo)
        assertNull(PrefsRoutes.ShortcutEdit().shortcutId)
        assertNull(PrefsRoutes.CategorySelect().categoryId)
        assertNull(PrefsRoutes.CategorySelect().accountId)
        assertNull(PrefsRoutes.ReceiverSelect().receiverId)
        assertNull(PrefsRoutes.AccountSelect().accountId)
        assertNull(PrefsRoutes.ProjectSelect().projectId)
        assertNull(PrefsRoutes.Database().scrollTo)
        assertNull(PrefsRoutes.Database().notificationId)
        assertNull(PrefsRoutes.Synchronization().action)
        assertNull(PrefsRoutes.Synchronization().notificationId)
    }

    @Test
    fun `deep link patterns are unchanged`() {
        assertEquals(
            "mwapp://prefs/transactions_preferences?scrollTo={scrollTo}",
            PrefsRoutes.Transactions.DEEP_LINK
        )
        assertEquals(
            "mwapp://prefs/database_preferences?scrollTo={scrollTo}&notificationId={notificationId}",
            PrefsRoutes.Database.DEEP_LINK
        )
        assertEquals(
            "mwapp://prefs/sync_preferences?action={action}&notificationId={notificationId}",
            PrefsRoutes.Synchronization.DEEP_LINK
        )
    }

    // Nav2 builds route patterns (and therefore analytics screen names) from serial names,
    // so they must stay equal to the former string routes.
    @Test
    fun `serial names match former string routes`() {
        val expected = mapOf<KSerializer<*>, String>(
            serializer<PrefsRoutes.Root>() to "prefs-root",
            serializer<PrefsRoutes.List>() to "prefs-list",
            serializer<PrefsRoutes.Security>() to "prefs-security",
            serializer<PrefsRoutes.SecurityPinEnter>() to "prefs-security-pin-enter",
            serializer<PrefsRoutes.Application>() to "prefs-application",
            serializer<PrefsRoutes.Transactions>() to "prefs-transactions",
            serializer<PrefsRoutes.ShortcutEdit>() to "prefs-shortcut-edit",
            serializer<PrefsRoutes.CategorySelect>() to "prefs-shortcut-edit-category",
            serializer<PrefsRoutes.ReceiverSelect>() to "prefs-shortcut-edit-receiver",
            serializer<PrefsRoutes.AccountSelect>() to "prefs-shortcut-edit-account",
            serializer<PrefsRoutes.ProjectSelect>() to "prefs-shortcut-edit-project",
            serializer<PrefsRoutes.Confirmations>() to "prefs-confirmations",
            serializer<PrefsRoutes.Database>() to "prefs-database",
            serializer<PrefsRoutes.DatabaseCsvImport>() to "prefs-database-csv-import",
            serializer<PrefsRoutes.Synchronization>() to "prefs-synchronization",
            serializer<PrefsRoutes.SynchronizationLog>() to "prefs-synchronization-log",
            serializer<PrefsRoutes.Analytics>() to "prefs-analytics",
            serializer<PrefsRoutes.PlatformSection>() to "prefs-section",
        )

        expected.forEach { (serializer, name) ->
            assertEquals(name, serializer.descriptor.serialName)
        }
    }
}
