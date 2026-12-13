package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import kotlin.uuid.Uuid

/** One row of the Dashboard Accounts widget. [muted]: excluded from the balance. */
@Immutable
data class DashboardAccountUiModel(
    val id: Uuid,
    val name: String,
    val balance: AccountBalance,
    val muted: Boolean
)
