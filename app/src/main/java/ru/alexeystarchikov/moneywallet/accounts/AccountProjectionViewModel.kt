package ru.alexeystarchikov.moneywallet.accounts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getNextPayDate
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNothingToExecute
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class AccountProjectionViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val accountIdFlow = MutableStateFlow(emptyGuid())
    private val monthsCountFlow = savedStateHandle.getStateFlow("months", 2)

    val monthsCount
        get() = monthsCountFlow

    val schedules
        get() = combine(
            accountIdFlow
                .filter { it.isNotEmpty() }
                .flatMapLatest { database.scheduledTransactionDao.getProjectionFlow(it) },
            monthsCountFlow,
            database.accountRepo.allWithCurrency
        ) { schedules, months, accounts ->
            schedules.forEach {
                it.currency = accounts.find { c -> c.account.id == it.account?.id }?.currency
                if (it.otherTransaction != null) {
                    it.otherAccount =
                        accounts.find { c -> c.account.id == it.otherTransaction?.accountId }?.account
                }
            }

            val maxDate = Calendar.getInstance(Locale.getDefault()).apply {
                resetTime()
                set(Calendar.DATE, 1)
                add(Calendar.MONTH, months)
            }.time
            val list = mutableListOf<ScheduledTransactionDetails>()
            for (schedule in schedules) {
                val item = schedule.copy(transaction = schedule.transaction.copy())
                if (item.transaction.type == ScheduleType.None || item.transaction.type == ScheduleType.Once) {
                    list.add(item.copy(transaction = item.transaction.copy(date = item.transaction.nextPayDate)))
                    continue
                }
                var first = true
                while (item.transaction.nextPayDate < maxDate && !item.transaction.isNothingToExecute()) {
                    list.add(item.copy(transaction = item.transaction.copy(date = item.transaction.nextPayDate)))
                    item.transaction.apply {
                        ++payedCount
                        nextPayDate = if (first) {
                            val history =
                                database.historyScheduledTransactionDao.getLastHistory(schedule.transaction.id)
                                    .first()
                            history?.let { this.getNextPayDate(it.nextPayDate) }
                                ?: this.getNextPayDate()
                        } else
                            this.getNextPayDate()
                    }
                    first = false
                }
            }
            list.sortedBy { it.transaction.date }
        }

    val currency
        get() = accountIdFlow
            .flatMapLatest { database.currencyRepo.getForAccountFlow(it) }

    val accountBalance
        get() = accountIdFlow.flatMapLatest {
            database.accountDao.getBalanceBeforeDate(
                it, Calendar.getInstance(Locale.getDefault()).apply { resetTime() }.time
            )
        }

    fun setAccountId(value: UUID) =
        accountIdFlow.update { value }

    fun setMonthCount(value: Int) =
        savedStateHandle.set("months", value)
}
