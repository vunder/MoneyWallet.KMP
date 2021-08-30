package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import java.lang.StringBuilder
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat

@Entity(
    tableName = "Currency",
    indices = [
        Index(name = "CurrencyIdIndex", value = ["CurrencyID"])
    ]
)
data class Currency(
    @ColumnInfo(name = "CurrencyID")
    var id: Int = 0,

    @ColumnInfo(name = "Name")
    var name: String = "",

    @ColumnInfo(name = "ISOCode")
    var isoCode: String = "",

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

    constructor(
        name: String,
        suffix: String?,
        digits: Int,
        isoCode: String,
        prefix: Boolean,
        main: Boolean
    ) : this(
        name = name,
        suffix = suffix,
        digits = digits,
        isoCode = isoCode,
        isPrefix = prefix,
        isMain = main
    )

    @JvmOverloads
    fun amountToText(amount: BigDecimal?, addSuffix: Boolean = true): String {
        val amountValue = amount ?: BigDecimal.ZERO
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
        get() = !(
                name.isBlank() ||
                        isoCode.isBlank() ||
                        suffix.isNullOrBlank()
                )

    override fun equals(other: Any?): Boolean {
        if (super.equals(other)) return true
        val otherCurrency = other as Currency?
        return name == otherCurrency?.name
                && isoCode == otherCurrency.isoCode
                && suffix == otherCurrency.suffix
                && isPrefix == otherCurrency.isPrefix
                && digits == otherCurrency.digits
                && isMain == otherCurrency.isMain
    }

    override fun hashCode(): Int = super.hashCode()
}
