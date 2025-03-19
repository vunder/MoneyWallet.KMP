package ru.alexeystarchikov.moneywallet.transaction_edit.domain

import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import kotlin.uuid.Uuid

sealed interface Id {
    data object Empty : Id

    data class TransactionId(val value: Uuid) : Id

    data class ScheduledTransactionId(val value: Uuid) : Id

    data class ScheduleRegularTransaction(val value: Uuid) : Id

    data class EditAndExecuteScheduleId(val value: Uuid) : Id
}

fun Id.isNotEmpty() =
    this != Id.Empty
            && (this is Id.TransactionId && this.value.isNotEmpty()
            || this is Id.ScheduledTransactionId && this.value.isNotEmpty())

fun Id.convert(): String =
    when (this) {
        is Id.Empty -> "Empty"
        is Id.TransactionId -> "Transaction|${value.asString()}"
        is Id.ScheduledTransactionId -> "ScheduledTransaction|${value.asString()}"
        is Id.ScheduleRegularTransaction -> "ScheduleRegularTransaction|${value.asString()}"
        is Id.EditAndExecuteScheduleId -> "EditAndExecute|${value.asString()}"
    }

fun String.toId(): Id =
    if (this == "Empty")
        Id.Empty
    else if (this.startsWith("Transaction|"))
        Id.TransactionId(this.split('|')[1].toUUID())
    else if (this.startsWith("ScheduledTransaction|"))
        Id.ScheduledTransactionId(this.split('|')[1].toUUID())
    else if (this.startsWith("ScheduleRegularTransaction|"))
        Id.ScheduleRegularTransaction(this.split('|')[1].toUUID())
    else if (this.startsWith("EditAndExecute|"))
        Id.EditAndExecuteScheduleId(this.split('|')[1].toUUID())
    else
        Id.Empty