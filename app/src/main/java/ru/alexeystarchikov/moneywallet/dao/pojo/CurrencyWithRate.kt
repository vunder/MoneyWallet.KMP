package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.Embedded
import androidx.room.Ignore
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate

class CurrencyWithRate {
    @Embedded
    lateinit var currency: Currency

    @Ignore
    var rate: CurrencyRate? = null

    val rateValue
        get() = rate?.rate ?: 1.0
}
