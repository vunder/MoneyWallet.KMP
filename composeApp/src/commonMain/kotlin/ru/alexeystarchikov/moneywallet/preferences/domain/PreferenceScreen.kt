package ru.alexeystarchikov.moneywallet.preferences.domain

sealed class PreferenceScreen {
    data object Security : PreferenceScreen()
    data object Application : PreferenceScreen()
    data object Transactions : PreferenceScreen()
    data object Shortcuts : PreferenceScreen()
    data object Confirmations : PreferenceScreen()
    data object Database : PreferenceScreen()
    data object Synchronization : PreferenceScreen()
    data object Analytics : PreferenceScreen()
    data object AppAbout : PreferenceScreen()
    data class Custom(val route: String) : PreferenceScreen()

    companion object {
        fun all() = listOf(
            Security,
            Application,
            Transactions,
            Shortcuts,
            Confirmations,
            Database,
            Synchronization,
            Analytics,
            AppAbout
        )

        fun from(value: String): PreferenceScreen =
            when (value) {
                "Security" -> Security
                "Application" -> Application
                "Transactions" -> Transactions
                "Shortcuts" -> Shortcuts
                "Confirmations" -> Confirmations
                "Database" -> Database
                "Synchronization" -> Synchronization
                "Analytics" -> Analytics
                "AppAbout" -> AppAbout
                else -> Application
            }
    }
}
