package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room3.Embedded
import androidx.room3.Relation
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionLocation

class TransactionWithLocation {
    @Embedded
    lateinit var transaction: Transaction

    @Relation(
        parentColumns = ["TransactionID"],
        entityColumns = ["ParentTransactionTransactionID"]
    )
    lateinit var location: TransactionLocation
}