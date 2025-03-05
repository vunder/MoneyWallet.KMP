package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.ImmutableList
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Immutable
data class AccountGroupUiModel(
    val id: Uuid,
    val name: String,
    val balance: AccountBalance,
    val accounts: ImmutableList<AccountUiModel>
)
