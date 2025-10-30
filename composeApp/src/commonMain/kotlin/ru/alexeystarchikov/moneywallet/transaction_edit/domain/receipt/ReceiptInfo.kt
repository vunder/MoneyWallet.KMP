package ru.alexeystarchikov.moneywallet.transaction_edit.domain.receipt

import kotlinx.serialization.Serializable

@Serializable
class ReceiptInfo {
    var kind: String? = null
    var id: String? = null

    /**
     * 3-получение данных
     */
    var status = 0
}
