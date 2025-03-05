package ru.alexeystarchikov.moneywallet.transaction_edit.domain.receipt

import kotlinx.serialization.Serializable

@Serializable
class ReceiptItem {
    var name: String? = null
    var sum = 0.0
    var quantity = 0.0
    var price = 0.0
}
