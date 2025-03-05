package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
sealed interface Id: Parcelable {
    @Parcelize
    data object Empty : Id

    @Parcelize
    data class TransactionId(val value: Uuid) : Id

    @Parcelize
    data class ScheduledTransactionId(val value: Uuid) : Id

    @Parcelize
    data class ScheduleRegularTransaction(val value: Uuid) : Id

    @Parcelize
    data class EditAndExecuteScheduleId(val value: Uuid) : Id
}

@OptIn(ExperimentalUuidApi::class)
fun Id.isNotEmpty() =
    this != Id.Empty
            && (this is Id.TransactionId && this.value.isNotEmpty()
            || this is Id.ScheduledTransactionId && this.value.isNotEmpty())
