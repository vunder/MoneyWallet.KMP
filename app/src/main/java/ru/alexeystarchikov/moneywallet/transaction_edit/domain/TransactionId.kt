package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import java.util.UUID

sealed interface Id: Parcelable {
    @Parcelize
    data object Empty : Id

    @Parcelize
    data class TransactionId(val value: UUID) : Id

    @Parcelize
    data class ScheduledTransactionId(val value: UUID) : Id

    @Parcelize
    data class ScheduleRegularTransaction(val value: UUID) : Id

    @Parcelize
    data class EditAndExecuteScheduleId(val value: UUID) : Id
}

fun Id.isNotEmpty() =
    this != Id.Empty
            && (this is Id.TransactionId && this.value.isNotEmpty()
            || this is Id.ScheduledTransactionId && this.value.isNotEmpty())
