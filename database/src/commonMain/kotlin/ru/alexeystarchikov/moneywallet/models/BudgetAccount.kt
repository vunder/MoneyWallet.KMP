package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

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
