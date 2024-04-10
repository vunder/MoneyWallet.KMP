package ru.alexeystarchikov.moneywallet.accounts_list_widget.domain

import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.models.AccountType

@Serializable
data class AccountModel(
    val id: String,
    val name: String,
    val type: AccountType,
    val imageData: String,
    val balance: String
)
