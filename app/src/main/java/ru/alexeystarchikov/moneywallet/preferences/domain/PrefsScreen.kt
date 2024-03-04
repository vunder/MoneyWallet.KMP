package ru.alexeystarchikov.moneywallet.preferences.domain

sealed class PrefsScreen(val route: String) {
    data object ListScreen : PrefsScreen("prefs-list")
    data object SecurityScreen : PrefsScreen("prefs-security")
    data object ApplicationScreen : PrefsScreen("prefs-application")
    data object TransactionsScreen : PrefsScreen("prefs-transactions")
    data object ShortcutsScreen : PrefsScreen("prefs-shortcuts")
    data object ShortcutEditScreen : PrefsScreen("prefs-shortcut-edit")
    data object ConfirmationsScreen : PrefsScreen("prefs-confirmations")
    data object DatabaseScreen : PrefsScreen("prefs-database")
    data object SynchronizationScreen : PrefsScreen("prefs-synchronization")
    data object SharedDataScreen : PrefsScreen("prefs-shared-data")
    data object NotificationsScreen : PrefsScreen("prefs-notifications")
    data object AnalyticsScreen : PrefsScreen("prefs-analytics")
    data object AboutScreen : PrefsScreen("prefs-about")

    fun withArgs(vararg parameters: String) =
        buildString {
            append(route)
            parameters.forEach {
                append('/')
                append(it)
            }
        }
}
