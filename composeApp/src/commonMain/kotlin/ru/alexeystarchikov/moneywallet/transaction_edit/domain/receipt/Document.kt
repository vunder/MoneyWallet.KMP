package ru.alexeystarchikov.moneywallet.transaction_edit.domain.receipt

import kotlinx.serialization.Serializable

@Serializable
class Document {
    var receipt: Receipt? = null
}
