package ru.alexeystarchikov.moneywallet.accounts.domain

sealed class AccountGroupEditError {
    data object NoError : AccountGroupEditError()
    data object EmptyName : AccountGroupEditError()
}