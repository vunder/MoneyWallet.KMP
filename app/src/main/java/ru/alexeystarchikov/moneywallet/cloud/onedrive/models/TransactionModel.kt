package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationModel
import kotlin.uuid.ExperimentalUuidApi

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
)  {

    @OptIn(ExperimentalUuidApi::class)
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
            model.ID = transactionNotification!!.Id.asString()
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
    }
}
