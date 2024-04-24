package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import java.util.UUID

@Immutable
data class AccountGroupUiModel(
    val id: UUID,
    val name: String,
    val balance: AccountBalance,
    val accounts: ImmutableList<AccountUiModel>
)
