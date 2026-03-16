package ru.alexeystarchikov.moneywallet.accounts.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import net.thauvin.erik.urlencoder.UrlEncoderUtil
import ru.alexeystarchikov.moneywallet.extensions.convertToString
import ru.alexeystarchikov.moneywallet.helpers.asString
import kotlin.uuid.Uuid

sealed class AccountDetailsScreen(val route: String) {
    data object Details : AccountDetailsScreen("account-details") {
        fun details(accountId: Uuid) = buildString {
            append(route)
            append('/')
            append(accountId.asString())
        }
    }

    data object Confirm : AccountDetailsScreen("account-details-confirm")
    data object Delete : AccountDetailsScreen("account-details-delete")
    data object Duplicate : AccountDetailsScreen("account-details-duplicate")
    data object Schedule : AccountDetailsScreen("account-details-schedule")
    data object ClearReceiver : AccountDetailsScreen("account-details-clear-receiver")
    data object ChangeReceiver : AccountDetailsScreen("account-details-change-receiver")
    data object ChangeCategory : AccountDetailsScreen("account-details-change-category")
    data object ClearProject : AccountDetailsScreen("account-details-clear-project")
    data object ChangeProject : AccountDetailsScreen("account-details-change-project")
    data object ClearTags : AccountDetailsScreen("account-details-clear-tags")
    data object ChangeTags : AccountDetailsScreen("account-details-change-tags")
    data object RemoveLocationData : AccountDetailsScreen("account-details-remove-location-data")
    data object RemoveAccount : AccountDetailsScreen("account-details-remove-account") {
        fun delete(accountId: Uuid, name: String) = buildString {
            append(route)
            append("/")
            append(accountId.asString())
            append("/")
            append(name)
        }
    }

    data object MatchBalanceConfirmation : AccountDetailsScreen("account-details-match-ask")
    data object MatchBalanceAmountDialog :
        AccountDetailsScreen("account-details-match-amount-dialog")

    data object MatchBalanceApplyDialog :
        AccountDetailsScreen("account-details-match-apply-dialog") {
        fun amount(value: BigDecimal) = buildString {
            append(route)
            append("/")
            append(UrlEncoderUtil.encode(value.convertToString()))
        }
    }

    data object AccountInterestSetup : AccountDetailsScreen("account-interest-setup") {
        val routeTemplate = "$route/{accountId}?day={day}&hour={hour}&minute={minute}"

        fun setupFor(accountId: Uuid, day: Int? = null, hour: Int? = null, minute: Int? = null) =
            buildString {
                append(route)
                append('/')
                append(accountId.asString())
                if (day != null && hour != null && minute != null) {
                    append("?day=$day&hour=$hour&minute=$minute")
                }
            }
    }
}
