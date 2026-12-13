package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import kotlin.uuid.Uuid

/**
 * One row of the Dashboard "Recent operations" widget (#80).
 * Transfer: [title] = "A → B", [amount] = sent; [received] only when the currencies differ.
 */
@Immutable
data class DashboardOperationUiModel(
    val id: Uuid,
    val title: String,
    val subtitle: String?,
    val amount: AccountBalance,
    val received: String?,
    val isTransfer: Boolean
)
