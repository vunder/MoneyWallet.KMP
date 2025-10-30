package ru.alexeystarchikov.moneywallet.transaction_edit.domain.receipt

import kotlinx.serialization.Serializable

@Serializable
class RootObject {
    /**
     * 3-получение данных
     */
    val status: Int? = null
    var ticket: Ticket? = null
}
