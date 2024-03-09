package ru.alexeystarchikov.moneywallet.preferences.domain

sealed class PrefsScreen(val route: String) {
    data object ListScreen : PrefsScreen("prefs-list")
    data object SecurityScreen : PrefsScreen("prefs-security")
    data object ApplicationScreen : PrefsScreen("prefs-application")
    data object TransactionsScreen : PrefsScreen("prefs-transactions")
    data object ShortcutsScreen : PrefsScreen("prefs-shortcuts")
    data object ShortcutEditScreen : PrefsScreen("prefs-shortcut-edit")
    data object AmountSelectScreen : PrefsScreen("prefs-shortcut-edit-amount")
    data object CategorySelectScreen : PrefsScreen("prefs-shortcut-edit-category")
    data object ReceiverSelectScreen : PrefsScreen("prefs-shortcut-edit-receiver")
    data object AccountSelectScreen : PrefsScreen("prefs-shortcut-edit-account")
    data object ProjectSelectScreen : PrefsScreen("prefs-shortcut-edit-project")
    data object ConfirmationsScreen : PrefsScreen("prefs-confirmations")
    data object DatabaseScreen : PrefsScreen("prefs-database")
    data object SynchronizationScreen : PrefsScreen("prefs-synchronization")
    data object SynchronizationLogScreen : PrefsScreen("prefs-synchronization-log")
    data object SharedDataScreen : PrefsScreen("prefs-shared-data")
    data object NotificationsScreen : PrefsScreen("prefs-notifications")
    data object AnalyticsScreen : PrefsScreen("prefs-analytics")
    data object AboutScreen : PrefsScreen("prefs-about")
}
