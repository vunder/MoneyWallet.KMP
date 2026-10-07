package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Ignore
import androidx.room3.Index
import androidx.room3.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Entity(
    tableName = "Currency",
    indices = [
        Index(name = "CurrencyIdIndex", value = ["CurrencyID"])
    ]
)
data class Currency(
    @PrimaryKey
    @ColumnInfo(name = "CurrencyID")
    var id: Uuid = emptyGuid(),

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
//    @Ignore
//    private var preserveDecimals = true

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

//    fun amountToText(amount: BigDecimal?, addSuffix: Boolean = true): String {
//        val amountValue = amount ?: BigDecimal.zero()
//        val stringAmount = StringBuilder(
//            currentPlatform.formatNumber(
//                try {
//                    amountValue.roundBy(digits).toDouble()
//                } catch (e: Throwable) {
//                    amountValue.toDouble()
//                },
//                if (preserveDecimals) digits else null
//            )
//        )
//        if (addSuffix) {
//            if (isPrefix) {
//                stringAmount.insert(0, suffix)
//            } else {
//                stringAmount.append(suffix)
//            }
//        }
//        return stringAmount.toString()
//    }
//
//    fun setPreserveDecimals(value: Boolean) {
//        preserveDecimals = value
//    }

    @Ignore
    val isValid: Boolean
        get() = !(
                name.isBlank() ||
                        isoCode.isBlank() ||
                        suffix.isNullOrBlank()
                )

    companion object {
        val UNKNOWN = Currency(
            name = "<unknown currency>",
            suffix = "?",
            digits = 2,
            isoCode = "???",
            isPrefix = false,
            isMain = false
        )
    }
}
