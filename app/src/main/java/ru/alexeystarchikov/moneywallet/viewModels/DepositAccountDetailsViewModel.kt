package ru.alexeystarchikov.moneywallet.viewModels

import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import java.math.BigDecimal
import javax.inject.Inject

class DepositAccountDetailsViewModel @Inject constructor(
    database: MoneyWalletDatabase,
    private val timeService: TimeService
) : AccountDetailsViewModel(database) {
    override fun mapAdditionalDetails(account: Account, currency: Currency): Map<String, String> {
        val result = mutableMapOf<String, String>()

        val now = timeService.getCurrent()
        val startDate = AccountHelper.getValue(
            account.additionalInfo,
            Account.SAVING_ACCOUNT_START_DATE,
            now.time
        )
        val endDate = AccountHelper.getValue(
            account.additionalInfo,
            Account.SAVING_ACCOUNT_END_DATE,
            now.time
        )
        val rate =
            AccountHelper.getValue(account.additionalInfo, Account.INTEREST_RATE_INFO, 0.0)
        if (startDate != endDate && rate > 0) {
            val daysBetween = 1 + (endDate.time - startDate.time) / 1000.0 / 60.0 / 60.0 / 24.0
            val periodRate = BigDecimal.valueOf(daysBetween * rate / 365.0 / 100.0)
            val balance = account.balance ?: mDatabase.accountDao.getBalance(account.id)
            val interest = balance.abs().multiply(periodRate)
            if (interest > BigDecimal.ZERO)
                result["PossibleInterest"] = currency.amountToText(interest)
        }
        return result
    }
}
