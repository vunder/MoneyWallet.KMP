package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Entity(
    tableName = "BudgetAccount",
    indices = [
        Index(name = "BudgetAccountBudgetIndex", value = ["ParentBudgetBudgetID"]),
        Index(name = "BudgetAccountAccountIndex", value = ["AccountAccountID"]),
        Index(name = "BudgetAccountIdIndex", value = ["BudgetAccountID"])
    ]
)
data class BudgetAccount(
    @PrimaryKey
    @ColumnInfo(name = "BudgetAccountID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "ParentBudgetBudgetID")
    var budgetId: Uuid,// = 0,

    @ColumnInfo(name = "AccountAccountID")
    var accountId: Uuid// = 0
) : SyncModel()
