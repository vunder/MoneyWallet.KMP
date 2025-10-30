package ru.alexeystarchikov.moneywallet.services.notifications

import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.services.notifications.models.SplitNotificationModel
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationModel

object ModelFactory {
    suspend fun toNotification(
        db: IMoneyWalletDatabase?,
        transaction: Transaction?
    ): TransactionNotification? {
        if (transaction == null) return null
        val notification = TransactionNotification()
        if (db != null) {
            notification.Transaction = toNotificationModel(transaction, db)
            if (transaction.otherTransactionId != null) {
                notification.OtherTransaction = toNotificationModel(
                    db.transactionDao.get(transaction.otherTransactionId!!),
                        db
                )
            }
        }
        return notification
    }

    private suspend fun toNotificationModel(
        transaction: Transaction?,
        db: IMoneyWalletDatabase
    ): TransactionNotificationModel? {
        if (transaction == null) {
            return null
        }
        val model = TransactionNotificationModel()
        model.Id = transaction.id
        if (transaction.receiverId != null) {
            model.Receiver = db.receiverDao.get(transaction.receiverId!!)
        }
        model.Date = transaction.date
        model.Account = db.accountDao.get(transaction.accountId) ?: Account.UNKNOWN
        model.Amount = transaction.amount
        if (transaction.categoryId != null) {
            model.Category = db.categoryDao.getFlow(transaction.categoryId!!).first()
        }
        if (transaction.projectId != null) {
            model.Project = db.projectDao.get(transaction.projectId!!)
        }
        model.Confirmed = transaction.isConfirmed
        model.Number = transaction.number
        model.Memo = transaction.memo
        model.Contact = transaction.contact
        model.Location = db.transactionDao.getLocation(transaction.id)
        val splits = db.transactionDao.getSplits(transaction.id)
        if (splits.isNotEmpty()) {
            model.Splits = mutableListOf()
            for (split in splits) {
                model.Splits!!.add(toNotificationModel(split, db))
            }
        }
        //        model.Images = db.getTransactionDao().getImages(transaction.getId());
        model.Tags = db.tagDao.getTags(transaction.id)
        if (model.Tags?.isEmpty() == true) model.Tags = null
        return model
    }

    private suspend fun toNotificationModel(
        split: Split,
        db: IMoneyWalletDatabase
    ): SplitNotificationModel {
        val model = SplitNotificationModel(
            id = split.id,
            amount = split.amount,
            category = if (split.categoryId != null) db.categoryDao.getFlow(split.categoryId!!)
                .first() else null,
            project = if (split.projectId != null) db.projectDao.get(split.projectId!!) else null,
            memo = split.memo
        )
        return model
    }
}
