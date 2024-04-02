package ru.alexeystarchikov.moneywallet.preferences.domain

import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinEnterMode
import java.util.UUID

sealed class PrefsScreen(val route: String) {
    data object ListScreen : PrefsScreen("prefs-list")
    data object SecurityScreen : PrefsScreen("prefs-security")
    data object SecurityPinEnterScreen : PrefsScreen("prefs-security-pin-enter") {
        fun setupNewPin() = buildString {
            append(route)
            append("?mode=${PinEnterMode.Create}")
        }

        fun askPinToDisable() = buildString {
            append(route)
            append("?mode=${PinEnterMode.AskToDisable}")
        }

        fun change() = buildString {
            append(route)
            append("?mode=${PinEnterMode.Update}")
        }
    }

    data object ApplicationScreen : PrefsScreen("prefs-application")
    data object TransactionsScreen : PrefsScreen("prefs-transactions")
    data object ShortcutsScreen : PrefsScreen("prefs-shortcuts")
    data object ShortcutEditScreen : PrefsScreen("prefs-shortcut-edit") {
        fun edit(shortcutId: String) = buildString {
            append(route)
            append("?shortcutId=$shortcutId")
        }
    }

    data object CategorySelectScreen : PrefsScreen("prefs-shortcut-edit-category") {
        fun selected(id: UUID) = buildString {
            append(route)
            append("?categoryId=${id.asString()}")
        }
    }
    data object ReceiverSelectScreen : PrefsScreen("prefs-shortcut-edit-receiver") {
        fun selected(id: UUID) = buildString {
            append(route)
            append("?receiverId=${id.asString()}")
        }
    }
    data object AccountSelectScreen : PrefsScreen("prefs-shortcut-edit-account") {
        fun selected(id: UUID) = buildString {
            append(route)
            append("?accountId=${id.asString()}")
        }
    }
    data object ProjectSelectScreen : PrefsScreen("prefs-shortcut-edit-project") {
        fun selected(id: UUID) = buildString {
            append(route)
            append("?projectId=${id.asString()}")
        }
    }
    data object ConfirmationsScreen : PrefsScreen("prefs-confirmations")
    data object DatabaseScreen : PrefsScreen("prefs-database")
    data object DatabaseCsvImportScreen : PrefsScreen("prefs-database-csv-import")
    data object SynchronizationScreen : PrefsScreen("prefs-synchronization")
    data object SynchronizationLogScreen : PrefsScreen("prefs-synchronization-log")
    data object SharedDataScreen : PrefsScreen("prefs-shared-data")
    data object NotificationsScreen : PrefsScreen("prefs-notifications")
    data object AnalyticsScreen : PrefsScreen("prefs-analytics")
    data object AboutScreen : PrefsScreen("prefs-about")
    data object UnavailableInFreeVersionScreen : PrefsScreen("prefs-unavailable-in-free-version") {
        fun feature(name: String) = buildString {
            append(route)
            append("?feature=$name")
        }
    }
}
