package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.Embedded
import androidx.room.Relation
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency

class AccountWithCurrency {
    @Embedded
    lateinit var account: Account

    @Relation(
        parentColumn = "CurrencyCurrencyID",
        entityColumn = "CurrencyID"
    )
    lateinit var currency: Currency

    override fun equals(other: Any?): Boolean {
        if (super.equals(other)) return true
        val otherInfo = other as? AccountWithCurrency
        return otherInfo?.account == this.account
                && otherInfo.currency.id == currency.id
    }

    fun hasNoCurrency() = !::currency.isInitialized
}
