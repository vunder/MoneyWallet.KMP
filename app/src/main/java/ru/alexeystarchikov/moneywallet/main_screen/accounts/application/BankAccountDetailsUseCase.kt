package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.accounts.domain.GetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.accounts.domain.CalculateInterestUseCase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

class BankAccountDetailsUseCase(
    database: MoneyWalletDatabase,
    private val getAccountInterestInfoUseCase: GetAccountInterestInfoUseCase,
    private val calculateInterestUseCase: CalculateInterestUseCase
) : DefaultAccountDetailsUseCase(database) {
    override suspend fun mapAdditionalDetails(
        result: MutableList<Pair<String, String>>,
        account: Account,
        currency: Currency
    ) {
        super.mapAdditionalDetails(result, account, currency)

        val confirmedBalance = database.accountDao.getConfirmedBalance(account.id).first()
        result.add("confirmed_balance" to currency.amountToText(confirmedBalance))

        val interestRate =
            AccountHelper.getValue(account.additionalInfo, Account.INTEREST_RATE_INFO, 0.0)
        if (abs(interestRate) > 1e-6) {
            result.add("interest_rate" to "$interestRate%")

            val interestPayDay = getAccountInterestInfoUseCase(account.id).first
            val startDate = Calendar.getInstance(Locale.getDefault()).apply {
                resetTime()
                this[Calendar.DATE] = interestPayDay ?: 1
                if (time > Date()) {
                    add(Calendar.MONTH, -1)
                }
            }.time
            val endDate = Calendar.getInstance(Locale.getDefault()).apply {
                time = startDate
                add(Calendar.MONTH, 1)
            }.time

            val interest = calculateInterestUseCase(account.id, interestRate, startDate, endDate)
            if (interest.abs().toDouble() > 10.0.pow(currency.digits * -2))
                result.add("bank_account_interest" to currency.amountToText(interest))

            if (interestPayDay != null) {
                result.add("interest_pay_day" to interestPayDay.toString())
            }
        }
    }
}
