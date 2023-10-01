package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.ColumnInfo
import androidx.room.Embedded
import ru.alexeystarchikov.moneywallet.models.Transaction

data class TransactionDetails (
    @Embedded
    var transaction: Transaction = Transaction(),

    @ColumnInfo(name = "HasSplits")
    var hasSplits: Boolean = false
)
