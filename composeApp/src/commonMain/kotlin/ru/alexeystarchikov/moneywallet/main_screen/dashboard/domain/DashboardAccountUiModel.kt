package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.persistentListOf
import kotlin.uuid.Uuid

/** One row of the Dashboard Accounts widget. [muted]: excluded from the balance. */
@Immutable
data class DashboardAccountUiModel(
    val id: Uuid,
    val name: String,
    val balance: AccountBalance,
    val muted: Boolean
)

/** Accounts widget state: up to [DashboardAccounts.LIMIT] rows; "All ([openCount])" shown when [hasMore]. */
@Immutable
data class DashboardAccountsUiState(
    val items: ImmutableList<DashboardAccountUiModel> = persistentListOf(),
    val openCount: Int = 0
) {
    val hasMore: Boolean get() = openCount > items.size

    companion object {
        val Empty = DashboardAccountsUiState()
    }
}
