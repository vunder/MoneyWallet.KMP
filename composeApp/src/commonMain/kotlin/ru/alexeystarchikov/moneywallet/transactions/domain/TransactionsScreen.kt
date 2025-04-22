package ru.alexeystarchikov.moneywallet.transactions.domain

import ru.alexeystarchikov.moneywallet.models.ReviewType

sealed class TransactionsScreen(val route: String) {
    data object List : TransactionsScreen("transactions-list") {
        fun navigate(reviewType: ReviewType) = buildString {
            append(route)
            append('/')
            append(reviewType.name)
        }
    }

    data object Confirm : TransactionsScreen("transactions-confirm")
    data object Delete : TransactionsScreen("transactions-delete")
    data object Duplicate : TransactionsScreen("transactions-duplicate")
    data object Schedule : TransactionsScreen("transactions-schedule")
    data object ClearReceiver : TransactionsScreen("transactions-clear-receiver")
    data object ChangeReceiver : TransactionsScreen("transactions-change-receiver")
    data object ChangeCategory : TransactionsScreen("transactions-change-category")
    data object ClearProject : TransactionsScreen("transactions-clear-project")
    data object ChangeProject : TransactionsScreen("transactions-change-project")
    data object ClearTags : TransactionsScreen("transactions-clear-tags")
    data object ChangeTags : TransactionsScreen("transactions-change-tags")
    data object RemoveLocationData : TransactionsScreen("transactions-remove-location-data")
}
