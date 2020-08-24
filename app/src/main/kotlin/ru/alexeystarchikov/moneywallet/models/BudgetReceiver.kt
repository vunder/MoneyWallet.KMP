package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey

@Entity(tableName = "BudgetReceiver")
data class BudgetReceiver(
        @PrimaryKey(autoGenerate = true)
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