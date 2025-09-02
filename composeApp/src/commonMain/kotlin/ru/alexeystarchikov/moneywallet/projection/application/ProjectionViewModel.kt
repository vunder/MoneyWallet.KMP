package ru.alexeystarchikov.moneywallet.projection.application

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.projection.domain.Period
import ru.alexeystarchikov.moneywallet.services.TimeService

class ProjectionViewModel(
    private val database: IMoneyWalletDatabase,
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor,
    private val platform: Platform,
    private val timeService: TimeService
) : ViewModel() {
    private val _monthsCountFlow = MutableStateFlow(6)
    val monthsCount = _monthsCountFlow.asStateFlow()
    val period = _monthsCountFlow
        .map {
            if (it <= 12)
                Period.Months(it)
            else
                Period.Years(it / 12)
        }

    fun setFactor(value: Float) = _monthsCountFlow.update {
        val length = value.toInt()
        val count = if (length < 12) length + 1 else (length - 10) * 12
        count
    }

    private val _schedules = combine(
        database.scheduledTransactionDao.getProjectionFlow(),
        _monthsCountFlow
    ) { items, monthsCount ->
        val maxDate = timeService.getLocalDate().let {
            LocalDate(it.year, it.month, 1).plus(monthsCount, DateTimeUnit.MONTH)
        }
    }

    private fun expandProjection(scheduledTransactions: List<ScheduleDetails>, maxDate: LocalDate) {

    }
}