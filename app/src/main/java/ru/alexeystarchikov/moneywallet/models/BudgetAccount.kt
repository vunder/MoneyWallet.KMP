package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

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
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "ParentBudgetBudgetID")
    var budgetId: UUID,// = 0,

    @ColumnInfo(name = "AccountAccountID")
    var accountId: UUID// = 0
) : SyncModel() {
    @Ignore
    constructor(accountId: UUID, budgetId: UUID) : this(
        id = emptyGuid(),
        accountId = accountId,
        budgetId = budgetId
    )
}
