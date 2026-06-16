package ru.alexeystarchikov.moneywallet.transactions.application

import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import kotlin.uuid.Uuid

class ConfirmTransactionsUseCase(
    private var database: IMoneyWalletDatabase
) {
    suspend operator fun invoke(transactionIds: List<Uuid>) {
        Log.d(
            "ConfirmTransactionsUseCase",
            "invoke count=${transactionIds.size}, items=${transactionIds.joinToString(",") { it.asString() }}"
        )
        database.runInTransaction {
            for (transactionId in transactionIds) {
                database.transactionDao.get(transactionId)?.let { transaction ->
                    confirmTransaction(transaction)
                }
            }
        }
    }

    private suspend fun confirmTransaction(transaction: Transaction) {
        val transactionDao = database.transactionDao
        val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
        transaction.isConfirmed = true
        transactionDao.update(transaction)
        if (transaction.otherTransactionId != null) {
            val otherTransaction = transactionDao.get(transaction.otherTransactionId!!)
            if (otherTransaction != null) {
                otherTransaction.isConfirmed = true
                transactionDao.update(otherTransaction)
            }
        }
        val newTransactionNotification = ModelFactory.toNotification(database, transaction)
        GlobalBus.post(
            TransactionNotificationPair(
                oldTransactionNotification,
                newTransactionNotification
            )
        )
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
    }
}
