package ru.alexeystarchikov.moneywallet.viewModels

import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.models.Account
import java.util.*
import javax.inject.Inject

class BankAccountAccountEditViewModel @Inject constructor(
    database: MoneyWalletDatabase, eventBus: EventBus
) : AccountEditViewModel(database, eventBus) {
    var startDate: Date
        get() = this.getAdditionalValue(Account.SAVING_ACCOUNT_START_DATE, Date())
        set(date) {
            this.setAdditionalValue(Account.SAVING_ACCOUNT_START_DATE, date)
        }

    var endDate: Date
        get() = this.getAdditionalValue(Account.SAVING_ACCOUNT_START_DATE, Date())
        set(date) {
            this.setAdditionalValue(Account.SAVING_ACCOUNT_START_DATE, date)
        }
}
