package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.persistentListOf

/** "All accounts" list and the summary above it */
@Immutable
data class AccountsTabUiModel(
    val open: ImmutableList<AccountRowUiModel> = persistentListOf(),
    val closed: ImmutableList<AccountRowUiModel> = persistentListOf(),
    /** null until accounts are loaded */
    val summary: AccountsSummaryUiModel? = null
)

/** Formatted [AccountsSummary] */
@Immutable
data class AccountsSummaryUiModel(
    val total: AccountBalance,
    val have: AccountBalance,
    val owe: AccountBalance
)
