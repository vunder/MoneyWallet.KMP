package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import ru.alexeystarchikov.moneywallet.StringUtils
import java.lang.StringBuilder
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat

@Entity(tableName = "Currency")
data class Currency(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "CurrencyID")
        var id: Int = 0,

        @ColumnInfo(name = "Name")
        var name: String = "",

        @ColumnInfo(name = "ISOCode")
        var iSOCode: String = "",

        @ColumnInfo(name = "Suffix")
        var suffix: String? = null,

        @ColumnInfo(name = "IsPrefix")
        var isPrefix: Boolean = false,

        @ColumnInfo(name = "Digits")
        var digits: Int = 2,

        @ColumnInfo(name = "IsMain")
        var isMain: Boolean = false
) : SyncModel() {
    @Ignore
    private var preserveDecimals = true

    constructor(name: String, suffix: String?, digits: Int, isoCode: String, prefix: Boolean, main: Boolean) : this(
            name = name,
            suffix = suffix,
            digits = digits,
            iSOCode = isoCode,
            isPrefix = prefix,
            isMain = main
    )

    @JvmOverloads
    fun amountToText(amount: BigDecimal?, addSuffix: Boolean = true): String {
        var amountValue = amount
        if (amountValue == null) {
            amountValue = BigDecimal.ZERO
        }
        val numberFormat = NumberFormat.getInstance()
        if (preserveDecimals) numberFormat.minimumFractionDigits = digits
        val stringAmount = StringBuilder(
                numberFormat.format(
                        amountValue!!.setScale(digits, RoundingMode.HALF_EVEN).toDouble()
                )
        )
        if (addSuffix) {
            if (isPrefix) {
                stringAmount.insert(0, suffix)
            } else {
                stringAmount.append(suffix)
            }
        }
        return stringAmount.toString()
    }

    fun setPreserveDecimals(value: Boolean) {
        preserveDecimals = value
    }

    val isValid: Boolean
        get() = !StringUtils.isEmpty(name) &&
                !StringUtils.isEmpty(iSOCode) &&
                !StringUtils.isEmpty(suffix)
}