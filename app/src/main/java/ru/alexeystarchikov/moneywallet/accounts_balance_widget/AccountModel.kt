package ru.alexeystarchikov.moneywallet.accounts_balance_widget

import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.models.AccountType

@Serializable
data class AccountModel(
    val name: String,
    val type: AccountType,
    val imageData: String,
    val balance: String
)
