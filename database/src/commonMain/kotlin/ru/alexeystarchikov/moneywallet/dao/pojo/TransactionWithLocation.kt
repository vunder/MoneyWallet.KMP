package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.Embedded
import androidx.room.Relation
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionLocation

class TransactionWithLocation {
    @Embedded
    lateinit var transaction: Transaction

    @Relation(
        parentColumn = "TransactionID",
        entityColumn = "ParentTransactionTransactionID"
    )
    lateinit var location: TransactionLocation
}