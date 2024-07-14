package ru.alexeystarchikov.moneywallet.transaction_edit.domain.receipt

import kotlinx.serialization.Serializable

@Serializable
class Receipt {
    //        public Date dateTime;
    var dateTime: Long = 0
    var user: String? = null
    var totalSum = 0.0
    var cashTotalSum = 0.0
    var ecashTotalSum = 0.0
    val operationType = 0
    var items: Array<ReceiptItem> = emptyArray()
}
