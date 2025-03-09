package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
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
