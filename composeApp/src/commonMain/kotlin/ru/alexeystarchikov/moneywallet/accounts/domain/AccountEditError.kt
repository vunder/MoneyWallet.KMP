package ru.alexeystarchikov.moneywallet.accounts.domain

sealed class AccountEditError {
    data object NoError : AccountEditError()
    data object EmptyName : AccountEditError()
}