package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Entity(
    tableName = "BudgetReceiver",
    indices = [
        Index(name = "BudgetReceiverIdIndex", value = ["BudgetReceiverID"])
    ]
)
data class BudgetReceiver(
    @PrimaryKey
    @ColumnInfo(name = "BudgetReceiverID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "ParentBudgetBudgetID")
    var budgetId: Uuid = emptyGuid(),

    @ColumnInfo(name = "ReceiverReceiverID")
    var receiverId: Uuid? = null
) : SyncModel()
