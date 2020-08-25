package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import java.util.*

@Entity(
        tableName = "CurrencyRate",
        indices = [Index(name = "CurrencyRateIndex", value = ["ParentCurrencyCurrencyID"])]
)
@TypeConverters(DateTypeConverter::class)
data class CurrencyRate(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "RateID")
        var id: Int = 0,

        @ColumnInfo(name = "ParentCurrencyCurrencyID")
        var parentCurrencyId: Int? = null,

        @ColumnInfo(name = "Date")
        var date: Date? = Date(),

        @ColumnInfo(name = "Rate")
        var rate: Double? = null
) : SyncModel() {
    private constructor(currency: Currency?) : this() {
        if (currency != null) {
            parentCurrencyId = currency.id
        }
    }

    internal constructor(rate: Double, currency: Currency?) : this(currency) {
        this.rate = rate
    }

    constructor(date: Date?, rate: Double?, currency: Currency?) : this(currency) {
        this.date = date
        this.rate = rate
    }
}