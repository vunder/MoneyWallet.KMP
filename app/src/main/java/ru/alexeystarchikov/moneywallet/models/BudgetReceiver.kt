package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

@Entity(
    tableName = "BudgetReceiver",
    indices = [
        Index(name = "BudgetReceiverIdIndex", value = ["BudgetReceiverID"])
    ]
)
data class BudgetReceiver(
    @PrimaryKey
    @ColumnInfo(name = "BudgetReceiverID")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "ParentBudgetBudgetID")
    var budgetId: UUID = emptyGuid(),

    @ColumnInfo(name = "ReceiverReceiverID")
    var receiverId: UUID? = null
) : SyncModel() {
    @Ignore
    constructor(receiverId: UUID?, budgetId: UUID) : this(emptyGuid(), budgetId, receiverId)
}
