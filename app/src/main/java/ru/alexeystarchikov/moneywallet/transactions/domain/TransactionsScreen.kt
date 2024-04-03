package ru.alexeystarchikov.moneywallet.transactions.domain

sealed class TransactionsScreen(val route: String) {
    data object List : TransactionsScreen("transactions-list")
    data object Confirm : TransactionsScreen("transactions-confirm")
    data object Delete : TransactionsScreen("transactions-delete")
    data object Duplicate : TransactionsScreen("transactions-duplicate")
    data object Schedule : TransactionsScreen("transactions-schedule")
    data object ChangeReceiver : TransactionsScreen("transactions-change-receiver")
    data object ChangeCategory : TransactionsScreen("transactions-change-category")
    data object ChangeProject : TransactionsScreen("transactions-change-project")
    data object RemoveLocationData : TransactionsScreen("transactions-remove-location-data")
}
