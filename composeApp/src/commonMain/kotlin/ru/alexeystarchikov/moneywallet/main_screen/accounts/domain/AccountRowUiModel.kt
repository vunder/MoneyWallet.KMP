package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import androidx.compose.runtime.Immutable

/** One row of the accounts tab */
@Immutable
data class AccountRowUiModel(
    val account: AccountUiModel,
    /** false - the account is excluded from the balance */
    val isInTotal: Boolean = true,
    /** Balance in the main currency; null when the account is already in it or the rate is unknown */
    val approximateBalance: String? = null
)
