package ru.alexeystarchikov.moneywallet.transaction_edit.domain.receipt

import kotlinx.serialization.Serializable

@Serializable
class Ticket {
    var document: Document? = null
}
