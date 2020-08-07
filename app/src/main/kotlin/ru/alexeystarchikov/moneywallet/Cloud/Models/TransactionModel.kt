package ru.alexeystarchikov.moneywallet.Cloud.Models

import android.os.Parcelable
import android.text.TextUtils
import kotlinx.android.parcel.Parcelize
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotificationModel
import ru.alexeystarchikov.moneywallet.StringUtils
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
            model.ID = Integer.toString(transactionNotification!!.Id)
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
            if (transactionNotification.Memo != null && !StringUtils.isEmpty(transactionNotification.Memo!!.trim { it <= ' ' })) {
                model.Memo = transactionNotification.Memo
            }
            if (transactionNotification.Number != null && !StringUtils.isEmpty(transactionNotification.Number!!.trim { it <= ' ' })) {
                model.Number = transactionNotification.Number
            }
            model.IsConfirmed = transactionNotification.Confirmed
            if (transactionNotification.Contact != null && !StringUtils.isEmpty(transactionNotification.Contact!!.trim { it <= ' ' })) {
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
            val date = DateTypeConverter.toDate(model.Date)
            if (date != null) transaction.date = date
            if (!StringUtils.isEmpty(model.Receiver)) {
                var receiver = db.receiverDao.find(model.Receiver)
                if (receiver == null) {
                    receiver = Receiver()
                    receiver.name = model.Receiver!!
                    receiver.id = db.receiverDao.add(receiver).toInt()
                }
                transaction.receiverId = receiver.id
            }
            transaction.amount = BigDecimal.valueOf(model.Amount!!.toDouble())
            if (!StringUtils.isEmpty(model.Category)) {
                val parts = model.Category!!.split(":").toTypedArray()
                var parentId: Int? = null
                var category: Category?
                for (i in parts.indices) {
                    category = if (parentId != null) db.categoryDao.find(parts[i], parentId) else db.categoryDao.find(parts[i])
                    if (category == null) {
                        category = Category(parts[i], transaction.amount.compareTo(BigDecimal.ZERO) > 0)
                        category.parentId = parentId
                        val name = StringBuilder(parts[0])
                        for (j in 1 until i) {
                            name.append(":").append(parts[j])
                        }
                        if (i > 0) {
                            name.append(":").append(parts[i])
                        }
                        category.fullName = name.toString()
                        parentId = db.categoryDao.add(category).toInt()
                    } else {
                        parentId = category.id
                    }
                }
                transaction.categoryId = parentId
            }
            if (!StringUtils.isEmpty(model.Project)) {
                val parts = model.Project!!.split(":").toTypedArray()
                var project = db.projectDao.findFullname(model.Project!!)
                if (project == null) {
                    if (parts.size == 1) {
                        project = Project(parts[0], null)
                        project.id = db.projectDao.add(project).toInt()
                    } else {
                        var parentId: Int? = null
                        for (i in parts.indices) {
                            project = if (parentId != null) db.projectDao.find(parts[i], parentId) else db.projectDao.find(parts[i])
                            if (project == null) {
                                project = Project(parts[i], null)
                                project.parentId = parentId
                                val fullNameParts = Arrays.copyOfRange(parts, 0, i + 1)
                                project.fullName = TextUtils.join(":", fullNameParts)
                                parentId = db.projectDao.add(project).toInt()
                            } else {
                                parentId = project.id
                            }
                        }
                    }
                }
                if (project != null) transaction.projectId = project.id
            }
            if (!StringUtils.isEmpty(model.Memo)) {
                transaction.memo = model.Memo
            }
            if (!StringUtils.isEmpty(model.Number)) {
                transaction.number = model.Number
            }
            transaction.isConfirmed = model.IsConfirmed
            if (!StringUtils.isEmpty(model.Contact)) {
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