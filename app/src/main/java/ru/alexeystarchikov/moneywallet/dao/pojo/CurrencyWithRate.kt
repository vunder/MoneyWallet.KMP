package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.Embedded
import androidx.room.Ignore
import ru.alexeystarchikov.moneywallet.models.Currency

class CurrencyWithRate {
    @Embedded
    lateinit var currency: Currency

    @Ignore
    var rate = 1.0
}
