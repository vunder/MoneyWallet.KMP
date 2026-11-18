package ru.alexeystarchikov.moneywallet.accounts.domain

import androidx.navigation3.runtime.NavKey
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.extensions.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.convertToString
import ru.alexeystarchikov.moneywallet.helpers.asString
import kotlin.uuid.Uuid

// Serial names keep the former string routes, so Nav2 route patterns,
// deep links and analytics screen names stay unchanged.
@Serializable
sealed interface AccountDetailsRoutes : NavKey {
    @Serializable
    @SerialName("account-details")
    data class Details(val accountId: String) : AccountDetailsRoutes {
        constructor(id: Uuid) : this(id.asString())

        companion object {
            const val DEEP_LINK = "mwapp://account-details/{accountId}"
        }
    }

    @Serializable
    @SerialName("account-details-confirm")
    data object Confirm : AccountDetailsRoutes

    @Serializable
    @SerialName("account-details-delete")
    data object Delete : AccountDetailsRoutes

    @Serializable
    @SerialName("account-details-clear-receiver")
    data object ClearReceiver : AccountDetailsRoutes

    @Serializable
    @SerialName("account-details-change-receiver")
    data object ChangeReceiver : AccountDetailsRoutes

    @Serializable
    @SerialName("account-details-change-category")
    data object ChangeCategory : AccountDetailsRoutes

    @Serializable
    @SerialName("account-details-clear-project")
    data object ClearProject : AccountDetailsRoutes

    @Serializable
    @SerialName("account-details-change-project")
    data object ChangeProject : AccountDetailsRoutes

    @Serializable
    @SerialName("account-details-clear-tags")
    data object ClearTags : AccountDetailsRoutes

    @Serializable
    @SerialName("account-details-change-tags")
    data object ChangeTags : AccountDetailsRoutes

    @Serializable
    @SerialName("account-details-remove-location-data")
    data object RemoveLocationData : AccountDetailsRoutes

    @Serializable
    @SerialName("account-details-remove-account")
    data class RemoveAccount(val accountId: String, val name: String) : AccountDetailsRoutes {
        constructor(id: Uuid, name: String) : this(id.asString(), name)
    }

    @Serializable
    @SerialName("account-details-match-ask")
    data object MatchBalanceConfirmation : AccountDetailsRoutes

    @Serializable
    @SerialName("account-details-match-amount-dialog")
    data object MatchBalanceAmount : AccountDetailsRoutes

    @Serializable
    @SerialName("account-details-match-apply-dialog")
    data class MatchBalanceApply(val amount: String) : AccountDetailsRoutes {
        constructor(value: BigDecimal) : this(value.convertToString())

        val value: BigDecimal
            get() = amount.convertToBigDecimal()
    }

    @Serializable
    @SerialName("account-interest-setup")
    data class InterestSetup(
        val accountId: String,
        val day: Int = 0,
        val hour: Int = 23,
        val minute: Int = 59
    ) : AccountDetailsRoutes {
        companion object {
            fun setupFor(accountId: Uuid, day: Int? = null, hour: Int? = null, minute: Int? = null) =
                if (day != null && hour != null && minute != null)
                    InterestSetup(accountId.asString(), day, hour, minute)
                else
                    InterestSetup(accountId.asString())
        }
    }
}
