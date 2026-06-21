package ru.alexeystarchikov.moneywallet.transactions.application

import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import kotlin.uuid.Uuid

class ChangeReceiverUseCase(
    private var database: IMoneyWalletDatabase
) {
    suspend operator fun invoke(receiverId: Uuid?, transactionIds: List<Uuid>) {
        database.runInTransaction {
            for (transactionId in transactionIds) {
                database.transactionDao.get(transactionId)?.let { transaction ->
                    changeReceiverTransaction(transaction, receiverId)
                    transaction.otherTransactionId?.let {
                        database.transactionDao.get(it)?.let { otherTransaction ->
                            changeReceiverTransaction(otherTransaction, receiverId)
                        }
                    }

                }
            }
        }
    }

    private suspend fun changeReceiverTransaction(transaction: Transaction, receiverId: Uuid?) {
        val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
        transaction.receiverId = receiverId
        database.transactionDao.update(transaction)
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
