package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import java.math.BigDecimal
import java.util.*

@Entity(tableName = "Budget")
@TypeConverters(DateTypeConverter::class, BudgetTypeTypeConverter::class, BigDecimalTypeConverter::class)
data class Budget(
        @PrimaryKey(autoGenerate = true)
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
) : SyncModel()