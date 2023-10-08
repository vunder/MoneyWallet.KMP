package ru.alexeystarchikov.moneywallet.calendar.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails

@Immutable
data class TransactionsCollection(
    val items: List<TransactionDetails>
)
