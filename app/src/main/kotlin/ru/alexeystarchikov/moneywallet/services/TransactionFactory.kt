package ru.alexeystarchikov.moneywallet.services

import android.content.Context
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.util.*

object TransactionFactory {
    @JvmStatic
    fun fromScheduledTransaction(scheduledTransaction: ScheduledTransaction, db: MoneyWalletDatabase?, context: Context?): Transaction {
        val transaction = Transaction()
        transaction.receiverId = scheduledTransaction.receiverId
        transaction.date = Calendar.getInstance(Locale.getDefault()).time
        transaction.accountId = scheduledTransaction.accountId
        transaction.amount = scheduledTransaction.amount
        transaction.categoryId = scheduledTransaction.categoryId
        transaction.projectId = scheduledTransaction.projectId
        transaction.isConfirmed = scheduledTransaction.isConfirmed
        if (scheduledTransaction.isGenerateNumber) {
            val numberText = db?.transactionDao?.getLatestNumber(transaction.accountId)
            var number = 1
            if (!numberText.isNullOrEmpty()) {
                number = numberText.toInt() + 1
            }
            transaction.number = number.toString()
        }
        if (scheduledTransaction.memo != null) {
            if (context != null) {
                val memo = MemoTemplatesHelper.processTemplates(context, scheduledTransaction.memo,
                        transaction.date)
                transaction.memo = memo
            } else {
                transaction.memo = scheduledTransaction.memo
            }
        }
        transaction.contact = scheduledTransaction.contact
        return transaction
    }
}
