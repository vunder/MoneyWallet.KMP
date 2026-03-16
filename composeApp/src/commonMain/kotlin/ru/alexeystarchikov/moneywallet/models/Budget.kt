package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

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
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = "",

    @ColumnInfo(name = "Type")
    var type: BudgetType = BudgetType.Monthly,

    @ColumnInfo(name = "AmountLimit")
    var limit: BigDecimal = BigDecimal.zero(),

    @ColumnInfo(name = "Balance")
    var balance: BigDecimal? = null,

    @ColumnInfo(name = "BalanceLastUpdate")
    var lastUpdate: LocalDateTime? = null,

    @ColumnInfo(name = "StartDate")
    var startDate: Int? = null,

    @ColumnInfo(name = "EndDate")
    var endDate: Int? = null
) : SyncModel()
