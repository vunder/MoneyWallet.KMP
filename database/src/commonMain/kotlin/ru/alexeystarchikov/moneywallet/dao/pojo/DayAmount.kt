package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room3.ColumnInfo
import androidx.room3.ColumnTypeConverters
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter

/** Amount (main currency) per calendar day; [day] is "YYYY-MM-DD". */
@ColumnTypeConverters(BigDecimalTypeConverter::class)
data class DayAmount(
    @ColumnInfo(name = "Day")
    val day: String,

    @ColumnInfo(name = "Amount")
    val amount: BigDecimal
)
