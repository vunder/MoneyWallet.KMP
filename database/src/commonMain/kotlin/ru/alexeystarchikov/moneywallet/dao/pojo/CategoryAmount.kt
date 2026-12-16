package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room3.ColumnInfo
import androidx.room3.ColumnTypeConverters
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import kotlin.uuid.Uuid

/** Amount (main currency) per category; [categoryId] null = uncategorised. */
@ColumnTypeConverters(BigDecimalTypeConverter::class)
data class CategoryAmount(
    @ColumnInfo(name = "CategoryID")
    val categoryId: Uuid?,

    @ColumnInfo(name = "Amount")
    val amount: BigDecimal
)
