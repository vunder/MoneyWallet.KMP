package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.Embedded
import androidx.room.Relation
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate

class CurrencyWithRate {
    @Embedded
    lateinit var currency: Currency

    @Relation(
        parentColumn = "CurrencyID",
        entityColumn = "ParentCurrencyCurrencyID"
    )
    lateinit var rates: List<CurrencyRate>
}
