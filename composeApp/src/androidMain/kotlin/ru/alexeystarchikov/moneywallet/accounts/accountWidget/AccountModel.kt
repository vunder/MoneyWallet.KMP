package ru.alexeystarchikov.moneywallet.accounts.accountWidget

import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.models.AccountType

@Serializable
data class AccountModel(
    val name: String,
    val type: AccountType,
    val balance: Double
)
