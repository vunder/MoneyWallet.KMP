package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.benasher44.uuid.Uuid
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid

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
