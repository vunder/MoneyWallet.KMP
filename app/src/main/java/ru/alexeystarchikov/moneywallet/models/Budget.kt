package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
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
    @PrimaryKey
    @ColumnInfo(name = "BudgetID")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = "",

    @ColumnInfo(name = "Type")
    var type: BudgetType = BudgetType.Monthly,

    @ColumnInfo(name = "AmountLimit")
    var limit: BigDecimal = BigDecimal.ZERO,

    @ColumnInfo(name = "Balance")
    var balance: BigDecimal? = null,

    @ColumnInfo(name = "BalanceLastUpdate")
    var lastUpdate: LocalDateTime? = null,

    @ColumnInfo(name = "StartDate")
    var startDate: Int? = null,

    @ColumnInfo(name = "EndDate")
    var endDate: Int? = null
) : SyncModel()
