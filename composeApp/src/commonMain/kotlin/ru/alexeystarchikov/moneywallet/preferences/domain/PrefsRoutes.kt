package ru.alexeystarchikov.moneywallet.preferences.domain

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.preferences.security.domain.PinEnterMode

// Serial names keep the former string routes, so Nav2 route patterns,
// deep links and analytics screen names stay unchanged.
@Serializable
sealed interface PrefsRoutes : NavKey {
    @Serializable
    @SerialName("prefs-root")
    data object Root : PrefsRoutes

    @Serializable
    @SerialName("prefs-list")
    data object List : PrefsRoutes

    @Serializable
    @SerialName("prefs-security")
    data object Security : PrefsRoutes

    @Serializable
    @SerialName("prefs-security-pin-enter")
    data class SecurityPinEnter(val mode: String) : PrefsRoutes {
        constructor(mode: PinEnterMode) : this(mode.name)

        val pinEnterMode: PinEnterMode
            get() = PinEnterMode.valueOf(mode)
    }

    @Serializable
    @SerialName("prefs-application")
    data object Application : PrefsRoutes

    @Serializable
    @SerialName("prefs-transactions")
    data class Transactions(val scrollTo: String? = null) : PrefsRoutes {
        companion object {
            const val DEEP_LINK = "mwapp://prefs/transactions_preferences?scrollTo={scrollTo}"
        }
    }

    @Serializable
    @SerialName("prefs-shortcut-edit")
    data class ShortcutEdit(val shortcutId: String? = null) : PrefsRoutes

    @Serializable
    @SerialName("prefs-shortcut-edit-category")
    data class CategorySelect(
        val categoryId: String? = null,
        val accountId: String? = null
    ) : PrefsRoutes

    @Serializable
    @SerialName("prefs-shortcut-edit-receiver")
    data class ReceiverSelect(val receiverId: String? = null) : PrefsRoutes

    @Serializable
    @SerialName("prefs-shortcut-edit-account")
    data class AccountSelect(val accountId: String? = null) : PrefsRoutes

    @Serializable
    @SerialName("prefs-shortcut-edit-project")
    data class ProjectSelect(val projectId: String? = null) : PrefsRoutes

    @Serializable
    @SerialName("prefs-confirmations")
    data object Confirmations : PrefsRoutes

    @Serializable
    @SerialName("prefs-database")
    data class Database(
        val scrollTo: String? = null,
        val notificationId: String? = null
    ) : PrefsRoutes {
        companion object {
            const val DEEP_LINK =
                "mwapp://prefs/database_preferences?scrollTo={scrollTo}&notificationId={notificationId}"
        }
    }

    @Serializable
    @SerialName("prefs-database-csv-import")
    data object DatabaseCsvImport : PrefsRoutes

    @Serializable
    @SerialName("prefs-synchronization")
    data class Synchronization(
        val action: String? = null,
        val notificationId: String? = null
    ) : PrefsRoutes {
        companion object {
            const val DEEP_LINK =
                "mwapp://prefs/sync_preferences?action={action}&notificationId={notificationId}"
        }
    }

    @Serializable
    @SerialName("prefs-synchronization-log")
    data object SynchronizationLog : PrefsRoutes

    @Serializable
    @SerialName("prefs-analytics")
    data object Analytics : PrefsRoutes

    // A PlatformSpecificPreferenceSection, identified by its name
    @Serializable
    @SerialName("prefs-section")
    data class PlatformSection(val name: String) : PrefsRoutes
}
