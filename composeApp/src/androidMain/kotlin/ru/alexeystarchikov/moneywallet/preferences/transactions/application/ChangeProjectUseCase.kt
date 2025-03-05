package ru.alexeystarchikov.moneywallet.preferences.transactions.application

import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class ChangeProjectUseCase(
    private val database: MoneyWalletDatabase
) {
    operator fun invoke(projectId: Uuid?, transactionIds: List<Uuid>) {
        for (transactionId in transactionIds) {
            database.transactionDao[transactionId]?.let { transaction ->
                changeProjectTransaction(transaction, projectId)
                transaction.otherTransactionId?.let {
                    database.transactionDao[it]?.let { otherTransaction ->
                        changeProjectTransaction(otherTransaction, projectId)
                    }
                }
            }
        }
    }

    private fun changeProjectTransaction(transaction: Transaction, projectId: Uuid?) {
        val oldTransactionNotification = ModelFactory.toNotification(database, transaction)
        val dao = database.transactionDao
        if (dao.hasSplits(transaction.id)) {
            //Updating split's project
            for (split in dao.getSplits(transaction.id)) {
                split.projectId = projectId
                dao.update(split)
            }
        } else {
            transaction.projectId = projectId
            dao.update(transaction)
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
