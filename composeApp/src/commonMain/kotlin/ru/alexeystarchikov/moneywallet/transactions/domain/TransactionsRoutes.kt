package ru.alexeystarchikov.moneywallet.transactions.domain

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.models.KpiDrillDown

// Serial names keep the former string routes, so Nav2 route patterns,
// deep links and analytics screen names stay unchanged.
@Serializable
sealed interface TransactionsRoutes : NavKey {
    // reviewType stays a String: TransactionsListViewModel reads it from SavedStateHandle as String
    @Serializable
    @SerialName("transactions-list")
    data class List(val reviewType: String) : TransactionsRoutes {
        constructor(type: KpiDrillDown) : this(type.wireName)

        val type: KpiDrillDown
            get() = requireNotNull(KpiDrillDown.parse(reviewType)) { "Unknown review type: $reviewType" }

        companion object {
            const val DEEP_LINK = "mwapp://transactions-list/{reviewType}"

            fun deepLinkUri(type: KpiDrillDown) = "mwapp://transactions-list/${type.wireName}"
        }
    }

    @Serializable
    @SerialName("transactions-confirm")
    data object Confirm : TransactionsRoutes

    @Serializable
    @SerialName("transactions-delete")
    data object Delete : TransactionsRoutes

    @Serializable
    @SerialName("transactions-clear-receiver")
    data object ClearReceiver : TransactionsRoutes

    @Serializable
    @SerialName("transactions-change-receiver")
    data object ChangeReceiver : TransactionsRoutes

    @Serializable
    @SerialName("transactions-change-category")
    data object ChangeCategory : TransactionsRoutes

    @Serializable
    @SerialName("transactions-clear-project")
    data object ClearProject : TransactionsRoutes

    @Serializable
    @SerialName("transactions-change-project")
    data object ChangeProject : TransactionsRoutes

    @Serializable
    @SerialName("transactions-clear-tags")
    data object ClearTags : TransactionsRoutes

    @Serializable
    @SerialName("transactions-change-tags")
    data object ChangeTags : TransactionsRoutes

    @Serializable
    @SerialName("transactions-remove-location-data")
    data object RemoveLocationData : TransactionsRoutes
}
