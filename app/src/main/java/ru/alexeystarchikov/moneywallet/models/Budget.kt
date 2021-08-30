package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import java.math.BigDecimal
import java.util.*

@Entity(
    tableName = "Budget",
    indices = [
        Index(name = "BudgetIdIndex", value = ["BudgetID"])
    ]
)
@TypeConverters(
    DateTypeConverter::class,
    BudgetTypeTypeConverter::class,
    BigDecimalTypeConverter::class
)
data class Budget(
    @ColumnInfo(name = "BudgetID")
    var id: Int = 0,

    @ColumnInfo(name = "Name")
    var name: String = "",

    @ColumnInfo(name = "Type")
    var type: BudgetType = BudgetType.Monthly,

    @ColumnInfo(name = "AmountLimit")
    var limit: BigDecimal = BigDecimal.ZERO,

    @ColumnInfo(name = "Balance")
    var balance: BigDecimal? = null,

    @ColumnInfo(name = "BalanceLastUpdate")
    var lastUpdate: Date? = null,

    @ColumnInfo(name = "StartDate")
    var startDate: Int? = null,

    @ColumnInfo(name = "EndDate")
    var endDate: Int? = null
) : SyncModel() {
    override fun equals(other: Any?): Boolean {
        if (super.equals(other)) return true
        val otherBudget = other as Budget?
        return name == otherBudget?.name
                && type == otherBudget.type
                && limit == otherBudget.limit
                && balance == otherBudget.balance
                && balance == otherBudget.balance
                && lastUpdate == otherBudget.lastUpdate
                && startDate == otherBudget.startDate
                && endDate == otherBudget.endDate
    }

    override fun hashCode(): Int = super.hashCode()
}
