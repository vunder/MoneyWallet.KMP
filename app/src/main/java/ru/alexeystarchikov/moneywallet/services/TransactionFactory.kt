package ru.alexeystarchikov.moneywallet.services

import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
object TransactionFactory {
    @JvmStatic
    fun fromScheduledTransaction(
        scheduledTransaction: ScheduledTransaction,
        db: MoneyWalletDatabase?,
        memoProcessor: MemoProcessor
    ): Transaction {
        val transaction = Transaction()
        transaction.receiverId = scheduledTransaction.receiverId
        transaction.date = currentLocalDateTime()
        transaction.accountId = scheduledTransaction.accountId
        transaction.amount = scheduledTransaction.amount
        transaction.categoryId = scheduledTransaction.categoryId
        transaction.projectId = scheduledTransaction.projectId
        transaction.isConfirmed = scheduledTransaction.isConfirmed
        if (scheduledTransaction.isGenerateNumber) {
            val numberText = db?.transactionDao?.getLatestNumber(transaction.accountId)
            var number = 1
            if (!numberText.isNullOrEmpty()) {
                try {
                    number = numberText.toInt() + 1
                    transaction.number = number.toString()
                } catch (e: Throwable) {
                    transaction.number = numberText
                    CrashesHelper.logError(
                        e,
                        "TransactionFactory.fromScheduledTransaction.numberText",
                        mutableMapOf("numberText" to numberText)
                    )
                }
            }
        }
        if (!scheduledTransaction.memo.isNullOrBlank()) {
            transaction.memo = memoProcessor.processTemplates(
                scheduledTransaction.memo,
                transaction.date
            )
        }
        transaction.contact = scheduledTransaction.contact
        return transaction
    }
}
