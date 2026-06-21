package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.ColumnTypeConverters
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Entity(
    tableName = "CurrencyRate",
    indices = [
        Index(name = "CurrencyRateIndex", value = ["ParentCurrencyCurrencyID"]),
        Index(name = "CurrencyRateIdIndex", value = ["RateID"])
    ]
)
@ColumnTypeConverters(DateTypeConverter::class)
data class CurrencyRate(
    @PrimaryKey
    @ColumnInfo(name = "RateID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "ParentCurrencyCurrencyID")
    var parentCurrencyId: Uuid? = null,

    @ColumnInfo(name = "Date")
    var date: LocalDateTime? = currentLocalDateTime(),

    @ColumnInfo(name = "Rate")
    var rate: Double? = null
) : SyncModel() {
    private constructor(currency: Currency?) : this() {
        parentCurrencyId = currency?.id
    }

    internal constructor(rate: Double, currency: Currency?) : this(currency) {
        this.rate = rate
    }

    constructor(date: LocalDateTime?, rate: Double?, currency: Currency?) : this(currency) {
        this.date = date
        this.rate = rate
    }
}
