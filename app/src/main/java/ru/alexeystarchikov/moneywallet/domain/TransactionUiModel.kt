package ru.alexeystarchikov.moneywallet.domain

import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.AccountType
import java.util.UUID

data class TransactionUiModel(
    val id: UUID = emptyGuid(),
    val date: String = "",
    val amountText: String = "",
    val isConfirmed: Boolean = false,
    val number: String? = null,
    val memo: String? = null,
    val contact: String? = null,
    val hasSplits: Boolean = false,
    val hasLocation: Boolean = false,
    val hasImages: Boolean = false,
    val accountName: String? = null,
    val accountType: AccountType = AccountType.Cash,
    val receiverName: String? = null,
    val categoryName: String? = null,
    val projectName: String? = null,
    val otherAccountName: String? = null
)
