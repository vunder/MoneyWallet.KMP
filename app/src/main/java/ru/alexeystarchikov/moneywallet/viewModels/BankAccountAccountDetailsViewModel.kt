package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.SavedStateHandle
import androidx.sqlite.db.SimpleSQLiteQuery
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject
import kotlin.math.pow

@HiltViewModel
class BankAccountAccountDetailsViewModel @Inject constructor(
    database: MoneyWalletDatabase,
    savedStateHandle: SavedStateHandle
) : AccountDetailsViewModel(database, savedStateHandle) {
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
        if (interestRate > 0) {
            val calendarFrom = Calendar.getInstance(Locale.getDefault()).apply {
                resetTime()
                this[Calendar.DATE] = 1
            }
            val startDateString = DateTypeConverter.toString(calendarFrom.time)

            val startBalance = database.transactionDao.sumTransactions(
                SimpleSQLiteQuery(
                    "SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=? AND Date<?",
                    arrayOf(account.id.asString(), startDateString)
                )
            )

            val calendarTo = Calendar.getInstance(Locale.getDefault()).apply {
                resetTime()
                this[Calendar.DATE] = 2
            }
            val endDate = Date()
            var interest = BigDecimal.ZERO
            val sql =
                "SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=? AND Date>=? AND Date<?"
            val dailyRate = BigDecimal.valueOf(interestRate / 100.0 / 365.0)
            while (calendarTo.time < endDate) {
                val dayChanges = database.transactionDao.sumTransactions(
                    SimpleSQLiteQuery(
                        sql,
                        arrayOf(
                            account.id.asString(),
                            startDateString,
                            DateTypeConverter.toString(calendarTo.time)
                        )
                    )
                )
                interest += (dayChanges + startBalance) * dailyRate

                calendarTo.add(Calendar.DATE, 1)
            }
            if (interest.abs().toDouble() > 10.0.pow(currency.digits * -2))
                result.add("bank_account_interest" to currency.amountToText(interest))
        }
    }
}
