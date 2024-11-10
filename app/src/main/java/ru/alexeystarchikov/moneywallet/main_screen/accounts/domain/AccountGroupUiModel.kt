package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import androidx.compose.runtime.Immutable
import com.benasher44.uuid.Uuid
import kotlinx.collections.immutable.ImmutableList

@Immutable
data class AccountGroupUiModel(
    val id: Uuid,
    val name: String,
    val balance: AccountBalance,
    val accounts: ImmutableList<AccountUiModel>
)
