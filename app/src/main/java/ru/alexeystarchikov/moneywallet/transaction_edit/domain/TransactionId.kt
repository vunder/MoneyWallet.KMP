package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import java.util.UUID

sealed interface Id {
    data object Empty : Id
    data class TransactionId(val value: UUID) : Id
    data class ScheduledTransactionId(val value: UUID) : Id
}

fun Id.isNotEmpty() =
    this != Id.Empty
            && (
            this is Id.TransactionId && this.value.isEmpty()
                    || this is Id.ScheduledTransactionId && this.value.isNotEmpty()
            )