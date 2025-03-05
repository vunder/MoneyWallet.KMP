package ru.alexeystarchikov.moneywallet.services

import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledSplit
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
object HistoryScheduledTransactionFactory {
    @JvmStatic
    fun fromScheduledTransaction(
        scheduledTransaction: ScheduledTransaction?,
        editMode: ScheduleEditHistory?,
        increaseTime: Boolean,
        executedId: Uuid?
    ): HistoryScheduledTransaction? {
        if (scheduledTransaction == null) {
            return null
        }
        return HistoryScheduledTransaction(executedTransactionId = executedId).apply {
            this.editMode = editMode!!
            processingDate = currentLocalDateTime().let {
                if (increaseTime)
                    it.date.atTime(LocalTime.fromMillisecondOfDay(it.time.toMillisecondOfDay() + 1))
                else
                    it
            }
            parentId = scheduledTransaction.id
            receiverId = scheduledTransaction.receiverId
            date = scheduledTransaction.date
            accountId = scheduledTransaction.accountId
            amount = scheduledTransaction.amount
            categoryId = scheduledTransaction.categoryId
            projectId = scheduledTransaction.projectId
            isConfirmed = scheduledTransaction.isConfirmed
            number = scheduledTransaction.number
            memo = scheduledTransaction.memo
            contact = scheduledTransaction.contact
            //item.setOtherId(scheduledTransaction.getOtherTransactionId());
            type = scheduledTransaction.type
            repeatPeriod = scheduledTransaction.repeatPeriod
            repeatCount = scheduledTransaction.repeatCount
            nextPayDate = scheduledTransaction.nextPayDate
            payedCount = scheduledTransaction.payedCount
            isWorkingDaysOnly = scheduledTransaction.isBusinessDaysOnly
            isExecuteAutomatically = scheduledTransaction.isExecuteAutomatically
            isGenerateNumber = scheduledTransaction.isGenerateNumber
        }
    }

    @JvmStatic
    fun fromScheduledSplit(scheduledSplit: ScheduledSplit): HistoryScheduledSplit {
        return HistoryScheduledSplit().apply {
            amount = scheduledSplit.amount
            categoryId = scheduledSplit.categoryId
            projectId = scheduledSplit.projectId
            memo = scheduledSplit.memo
        }
    }
}
