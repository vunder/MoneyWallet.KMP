package ru.alexeystarchikov.moneywallet.services

import ru.alexeystarchikov.moneywallet.models.*
import java.util.*

object HistoryScheduledTransactionFactory {
    @JvmStatic
    fun fromScheduledTransaction(
        scheduledTransaction: ScheduledTransaction?,
        editMode: ScheduleEditHistory?,
        increaseTime: Boolean,
        executedId: UUID?
    ): HistoryScheduledTransaction? {
        if (scheduledTransaction == null) {
            return null
        }
        return HistoryScheduledTransaction(executedTransactionId = executedId).apply {
            this.editMode = editMode!!
            processingDate = Calendar.getInstance(Locale.getDefault())
                .apply {
                    if (increaseTime)
                        add(Calendar.MILLISECOND, 1)
                }.time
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
