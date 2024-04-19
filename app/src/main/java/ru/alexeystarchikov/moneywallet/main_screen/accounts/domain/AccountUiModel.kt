package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.models.AccountType
import java.util.UUID

@Immutable
data class AccountUiModel(
    val id: UUID,
    val name: String,
    val type: AccountType,
    val image: ByteArray? = null,
    val balance: AccountBalance
)
