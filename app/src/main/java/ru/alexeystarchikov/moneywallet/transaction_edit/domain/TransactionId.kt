package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import java.util.UUID

sealed interface Id {
    @Parcelize
    data object Empty : Id, Parcelable

    @Parcelize
    data class TransactionId(val value: UUID) : Id, Parcelable

    @Parcelize
    data class ScheduledTransactionId(val value: UUID) : Id, Parcelable
}

fun Id.isNotEmpty() =
    this != Id.Empty
            && (this is Id.TransactionId && this.value.isNotEmpty()
            || this is Id.ScheduledTransactionId && this.value.isNotEmpty())