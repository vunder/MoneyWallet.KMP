package ru.alexeystarchikov.moneywallet.transactions.application

import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import kotlin.uuid.Uuid

class ChangeCategoryUseCase(
    private val database: IMoneyWalletDatabase
) {
    suspend operator fun invoke(categoryId: Uuid, transactionIds: List<Uuid>) {
        database.runInTransaction {
            for (transactionId in transactionIds) {
                database.transactionDao.get(transactionId)?.let { transaction ->
                    changeCategoryTransaction(transaction, categoryId)
                    transaction.otherTransactionId?.let {
                        database.transactionDao.get(it)?.let { otherTransaction ->
                            changeCategoryTransaction(otherTransaction, categoryId)
                        }
                    }
                }
            }
        }
    }

    private suspend fun changeCategoryTransaction(transaction: Transaction, categoryId: Uuid) {
        if (transaction.otherTransactionId == null) {
            val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
            if (database.transactionDao.hasSplits(transaction.id)) {
                //Updating split's project
                for (split in database.transactionDao.getSplits(transaction.id)) {
                    split.categoryId = categoryId
                    database.transactionDao.update(split)
                }
            } else {
                transaction.categoryId = categoryId
                database.transactionDao.update(transaction)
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
}
