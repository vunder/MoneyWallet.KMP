package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.persistentListOf

/** "All accounts" list and the summary above it */
@Immutable
data class AccountsTabUiModel(
    /** The first section: all accounts, or only open ones */
    val accounts: ImmutableList<AccountRowUiModel> = persistentListOf(),
    /** The "Closed accounts" section; empty when closed accounts are in [accounts] */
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
