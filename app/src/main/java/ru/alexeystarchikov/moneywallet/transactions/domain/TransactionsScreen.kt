package ru.alexeystarchikov.moneywallet.transactions.domain

sealed class TransactionsScreen(val route: String) {
    data object List : TransactionsScreen("transactions-list")
}
