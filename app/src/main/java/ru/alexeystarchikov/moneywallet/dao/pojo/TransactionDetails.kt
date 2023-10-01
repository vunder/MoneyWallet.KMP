package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Relation
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.Transaction

data class TransactionDetails(
    @Embedded
    var transaction: Transaction = Transaction(),

    @ColumnInfo(name = "HasSplits")
    var hasSplits: Boolean = false,

    @Relation(
        parentColumn = "AccountAccountID",
        entityColumn = "AccountID"
    )
    var account: Account? = null,

    @Relation(
        parentColumn = "ReceiverReceiverID",
        entityColumn = "ReceiverID"
    )
    var receiver: Receiver? = null,

    @Relation(
        parentColumn = "CategoryCategoryID",
        entityColumn = "CategoryID"
    )
    var category: Category? = null,

    @Relation(
        parentColumn = "ProjectProjectID",
        entityColumn = "ProjectID"
    )
    var project: Project? = null,
)
