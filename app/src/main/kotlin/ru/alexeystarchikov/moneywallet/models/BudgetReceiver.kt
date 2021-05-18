package ru.alexeystarchikov.moneywallet.models

import androidx.room.*

@Entity(
    tableName = "BudgetReceiver",
    indices = [
        Index(name = "BudgetReceiverIdIndex", value = ["BudgetReceiverID"])
    ]
)
data class BudgetReceiver(
    @ColumnInfo(name = "BudgetReceiverID")
    var id: Int = 0,

    @ColumnInfo(name = "ParentBudgetBudgetID")
    var budgetId: Int = 0,

    @ColumnInfo(name = "ReceiverReceiverID")
    var receiverId: Int? = null
) : SyncModel() {
    @Ignore
    constructor(receiverId: Int, budgetId: Int) : this(0, budgetId, receiverId)
}
