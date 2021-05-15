package ru.alexeystarchikov.moneywallet.cloud.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationModel
import ru.alexeystarchikov.moneywallet.models.*
import java.math.BigDecimal
import java.util.*

@Parcelize
data class TransactionModel(
        var ID: String? = null,
        var Account: String? = null,
        var Date: String? = null,
        var Receiver: String? = null,
        var Amount: String? = null,
        var Category: String? = null,
        var Project: String? = null,
        var Memo: String? = null,
        var Number: String? = null,
        var IsConfirmed: Boolean = false,
        var Contact: String? = null,
        var Splits: MutableList<SplitModel>? = null,
        var Position: LocationModel? = null,
        var Tags: List<String>? = null,
        var OtherTransaction: TransactionModel? = null
) : Parcelable {

    companion object {
        fun toTransactionModel(transactionNotification: TransactionNotification): TransactionModel {
            val model = processTransactionModel(transactionNotification.Transaction)
            if (transactionNotification.OtherTransaction != null) {
                model.OtherTransaction = processTransactionModel(transactionNotification.OtherTransaction)
            }
            return model
        }

        private fun processTransactionModel(transactionNotification: TransactionNotificationModel?): TransactionModel {
            val model = TransactionModel()
            model.ID = transactionNotification!!.Id.toString()
            model.Account = transactionNotification.Account!!.name
            model.Date = DateTypeConverter.toString(transactionNotification.Date)
            if (transactionNotification.Receiver != null) {
                model.Receiver = transactionNotification.Receiver!!.name
            }
            model.Amount = transactionNotification.Amount.toString()
            if (transactionNotification.Category != null) {
                model.Category = transactionNotification.Category!!.fullName
            }
            if (transactionNotification.Project != null) {
                model.Project = transactionNotification.Project!!.fullName
            }
            if (transactionNotification.Memo != null && transactionNotification.Memo!!.trim { it <= ' ' }
                    .isNotBlank()) {
                model.Memo = transactionNotification.Memo
            }
            if (transactionNotification.Number != null && transactionNotification.Number!!.trim { it <= ' ' }
                    .isNotBlank()) {
                model.Number = transactionNotification.Number
            }
            model.IsConfirmed = transactionNotification.Confirmed
            if (transactionNotification.Contact != null && transactionNotification.Contact!!.trim { it <= ' ' }
                    .isNotBlank()) {
                model.Contact = transactionNotification.Contact
            }
            if (transactionNotification.Splits != null) {
                for (split in transactionNotification.Splits!!) {
                    if (model.Splits == null) {
                        model.Splits = ArrayList()
                    }
                    SplitModel.toSplitModel(split)?.let { model.Splits!!.add(it) }
                }
            }
            model.Position = LocationModel.toLocationModel(transactionNotification.Location)
            if (transactionNotification.Tags != null) {
                model.Tags = ArrayList(transactionNotification.Tags!!)
            }
            return model
        }

        fun toTransaction(model: TransactionModel, db: MoneyWalletDatabase): Transaction? {
            val (id) = db.accountDao.find(model.Account) ?: return null
            val transaction = Transaction()
            transaction.accountId = id
            transaction.date = DateTypeConverter.toDate(model.Date)
            if (!model.Receiver.isNullOrBlank()) {
                var receiver = db.receiverDao.findExact(model.Receiver)
                if (receiver == null) {
                    receiver = Receiver()
                    receiver.name = model.Receiver!!
                    receiver.id = db.receiverDao.add(receiver).toInt()
                }
                transaction.receiverId = receiver.id
            }
            transaction.amount = BigDecimal.valueOf(model.Amount!!.toDouble())
            if (!model.Category.isNullOrBlank()) {
                val parts = model.Category!!.split(":").toTypedArray()
                var parentId: Int? = null

                var category: Category?
                for (i in parts.indices) {
                    category = if (parentId != null) db.categoryDao.findExact(parts[i], parentId) else db.categoryDao.findExact(parts[i])
                    if (category == null) {
                        category = Category(parts[i], transaction.amount > BigDecimal.ZERO)
                        category.parentId = parentId
                        val name = StringBuilder(parts[0])
                        for (j in 1 until i) {
                            name.append(":").append(parts[j])
                        }
                        if (i > 0) {
                            name.append(":").append(parts[i])
                        }
                        category.fullName = name.toString()
                        category.id = db.categoryDao.add(category).toInt()
                        parentId = category.id
                    } else {
                        parentId = category.id
                    }
                }
                transaction.categoryId = parentId
            }
            if (!model.Project.isNullOrBlank()) {
                val parts = model.Project!!.split(":").toTypedArray()
                var project = db.projectDao.findFullname(model.Project!!)
                var parentId: Int? = null
                if (project == null) {
                    if (parts.size == 1) {
                        project = Project(parts[0], null)
                        parentId = db.projectDao.add(project).toInt()
                    } else {
                        for (i in parts.indices) {
                            project = if (parentId != null) db.projectDao.findExact(parts[i], parentId) else db.projectDao.findExact(parts[i])
                            if (project == null) {
                                project = Project(parts[i], null)
                                project.parentId = parentId
                                val fullNameParts = parts.copyOfRange(0, i + 1)
                                project.fullName = fullNameParts.joinToString(":")
                                parentId = db.projectDao.add(project).toInt()
                            } else {
                                parentId = project.id
                            }
                        }
                    }
                }
                transaction.projectId = parentId
            }
            if (!model.Memo.isNullOrBlank()) {
                transaction.memo = model.Memo
            }
            if (!model.Number.isNullOrBlank()) {
                transaction.number = model.Number
            }
            transaction.isConfirmed = model.IsConfirmed
            if (!model.Contact.isNullOrBlank()) {
                transaction.contact = model.Contact
            }
            if (model.Splits != null && model.Splits!!.size > 0) {
                transaction.categoryId = null
                transaction.projectId = null
            }
            return transaction
        }
    }
}
