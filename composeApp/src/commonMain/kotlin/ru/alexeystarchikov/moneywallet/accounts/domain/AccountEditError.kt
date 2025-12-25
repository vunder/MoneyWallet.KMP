package ru.alexeystarchikov.moneywallet.accounts.domain

import androidx.compose.runtime.Immutable

@Immutable
sealed class AccountEditError {
    data object NoError : AccountEditError()
    data object EmptyName : AccountEditError()
}
