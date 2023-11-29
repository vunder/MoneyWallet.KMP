package ru.alexeystarchikov.moneywallet.preferences.domain

sealed class PreferenceScreen {
    data object Security : PreferenceScreen()
    data object Application : PreferenceScreen()
    data object Transactions : PreferenceScreen()
    data object Shortcuts : PreferenceScreen()
    data object Confirmations : PreferenceScreen()
    data object Database : PreferenceScreen()
    data object Synchronization : PreferenceScreen()
    data object SharedData : PreferenceScreen()
    data object Notifications : PreferenceScreen()
    data object AnonymousStatistics : PreferenceScreen()
    data object AppAbout : PreferenceScreen()
    data object AppPurchase : PreferenceScreen()

    override fun toString(): String =
        this.javaClass.name

    companion object {
        fun from(value: String): PreferenceScreen =
            when (value) {
                "Security" -> Security
                "Application" -> Application
                "Transactions" -> Transactions
                "Shortcuts" -> Shortcuts
                "Confirmations" -> Confirmations
                "Database" -> Database
                "Synchronization" -> Synchronization
                "SharedData" -> SharedData
                "Notifications" -> Notifications
                "AnonymousStatistics" -> AnonymousStatistics
                "AppAbout" -> AppAbout
                "AppPurchase" -> AppPurchase
                else -> Application
            }

    }
}
