package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

@Entity(
    tableName = "CurrencyRate",
    indices = [
        Index(name = "CurrencyRateIndex", value = ["ParentCurrencyCurrencyID"]),
        Index(name = "CurrencyRateIdIndex", value = ["RateID"])
    ]
)
@TypeConverters(DateTypeConverter::class)
data class CurrencyRate(
    @PrimaryKey
    @ColumnInfo(name = "RateID")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "ParentCurrencyCurrencyID")
    var parentCurrencyId: UUID? = null,

    @ColumnInfo(name = "Date")
    var date: Date? = Date(),

    @ColumnInfo(name = "Rate")
    var rate: Double? = null
) : SyncModel() {
    private constructor(currency: Currency?) : this() {
        parentCurrencyId = currency?.id
    }

    internal constructor(rate: Double, currency: Currency?) : this(currency) {
        this.rate = rate
    }

    constructor(date: Date?, rate: Double?, currency: Currency?) : this(currency) {
        this.date = date
        this.rate = rate
    }
}
