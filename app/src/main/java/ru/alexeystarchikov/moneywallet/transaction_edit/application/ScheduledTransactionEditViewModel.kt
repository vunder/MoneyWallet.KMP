package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getNextPayDate
import ru.alexeystarchikov.moneywallet.helpers.ifEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.removeLineBreaks
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.Id
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory
import java.math.BigDecimal
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Date
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ScheduledTransactionEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    database: MoneyWalletDatabase,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
    appPreferenceAccessor: ApplicationPreferenceAccessor,
    locationObserver: LocationObserver,
    categoryUiModelFactory: CategoryUiModelFactory,
    splitDataModelFactory: SplitDataModelFactory,
    contactsReader: SystemContactsProvider,
    private val memoProcessor: MemoProcessor
) : TransactionEditViewModel1(
    savedStateHandle,
    database,
    transactionPreferenceAccessor,
    appPreferenceAccessor,
    locationObserver,
    categoryUiModelFactory,
    splitDataModelFactory,
    contactsReader
) {
    private val _scheduleType = savedStateHandle.getStateFlow("schedule-type", ScheduleType.Once)
    private val _repeatPeriod = savedStateHandle.getStateFlow<Int?>("schedule-repeat-period", null)
    private val _repeatCount = savedStateHandle.getStateFlow<Int?>("schedule-repeat-count", null)
    private val _payedCount = savedStateHandle.getStateFlow("schedule-payed-count", 0)
    private val _businessDaysOnly =
        savedStateHandle.getStateFlow("schedule-business-days-only", false)
    private val _executeAutomatically =
        savedStateHandle.getStateFlow("schedule-execute-automatically", false)
    private val _generateNumber = savedStateHandle.getStateFlow("schedule-generate-number", false)

    override fun setId(value: UUID) {
        savedStateHandle["id"] = Id.ScheduledTransactionId(value)
        setDuplicate(false)
    }

    val scheduleType = _scheduleType
    val repeatCount = _repeatCount
    val repeatPeriod = _repeatPeriod
    val daysOfWeek = _scheduleType
        .filter { it == ScheduleType.EveryDaysOfWeek }
        .flatMapLatest { _repeatPeriod.filterNotNull() }
        .map { period ->
            (0..6).map {
                val shift = 1 shl it
                if (period and shift != 0)
                    it
                else
                    -1
            }.filter { it >= 0 }
        }
    val dayOfWeek = _scheduleType
        .filter { it == ScheduleType.EverySomeDayOfWeekOfMonth }
        .flatMapLatest { _repeatPeriod }
        .map { it ?: 0 }
        .map { period -> period.extractDayOfWeek() }
    val weekOfMonth = _scheduleType
        .filter { it == ScheduleType.EverySomeDayOfWeekOfMonth }
        .flatMapLatest { _repeatPeriod }
        .map { it ?: 0 }
        .map { period -> period.extractWeekOfMonth() }

    val businessDaysOnly = _businessDaysOnly
    val executeAutomatically = _executeAutomatically
    val generateNumber = _generateNumber

    fun isScheduleCorrect(): Boolean {
        val type = _scheduleType.value
        val period = _repeatPeriod.value
        var isCorrect = false

        if (type == ScheduleType.EveryDaysOfWeek) {
            if (period != null) {
                for (i in 0..6) {
                    val shift = 1 shl i
                    if (period and shift != 0) {
                        isCorrect = true
                        break
                    }
                }
            }
        } else {
            val isPeriodic =
                type == ScheduleType.EveryNDays || type == ScheduleType.EveryNWeeks || type == ScheduleType.EveryNMonths
            isCorrect = !isPeriodic || period != null && period > 0
        }

        return isCorrect
    }

    fun setScheduleType(value: ScheduleType) {
        savedStateHandle["schedule-type"] = value
        savedStateHandle["schedule-repeat-period"] = null
        savedStateHandle["schedule-repeat-count"] = null
        changed()
    }

    fun setRepeatCount(value: Int) =
        savedStateHandle.set("schedule-repeat-count", if (value > 0) value else null)

    fun setRepeatPeriod(value: Int) =
        savedStateHandle.set("schedule-repeat-period", if (value > 0) value else null)

    fun setDaysOfWeek(value: List<Int>) {
        var period = 0
        value.forEach {
            period = period or (1 shl it)
        }
        setRepeatPeriod(period)
    }

    fun setDayOfWeek(value: Int) {
        var period = _repeatPeriod.value ?: 0
        period = (value % 7 and 0xFF) + (period.extractWeekOfMonth() shl 8)
        setRepeatPeriod(period)
    }

    fun setWeekOfMonth(value: Int) {
        var period = _repeatPeriod.value ?: 0
        period = period.extractDayOfWeek() + ((value and 0xFF) shl 8)
        setRepeatPeriod(period)
    }

    private fun Int.extractDayOfWeek() = (this and 0xFF) % 7
    private fun Int.extractWeekOfMonth() = this shr 8 and 0xFF

    fun setBusinessDaysOnly(value: Boolean) =
        savedStateHandle.set("schedule-business-days-only", value)

    fun setExecuteAutomatically(value: Boolean) =
        savedStateHandle.set("schedule-execute-automatically", value)

    fun setGenerateNumber(value: Boolean) = savedStateHandle.set("schedule-generate-number", value)

    private fun updateNextPayDate() {
        val dt = Date.from(_date.value.atZone(ZoneId.systemDefault()).toInstant())
        savedStateHandle["schedule-next-pay-date"] = _scheduleType.value.getNextPayDate(
            dt,
            dt,
            _payedCount.value,
            _repeatPeriod.value,
            _businessDaysOnly.value
        )
    }

    init {
        viewModelScope.launch {
            combine(
                _id.filter { it is Id.ScheduledTransactionId },
                _duplicate
            ) { id, duplicate ->
                Pair((id as Id.ScheduledTransactionId).value, duplicate)
            }.collect { (id, duplicate) ->
                val transaction = if (id.isNotEmpty())
                    database.scheduledTransactionDao.getItem(id)
                else
                    null

                savedStateHandle["date"] = if (!duplicate)
                    transaction?.date
                        ?.toInstant()
                        ?.atZone(ZoneId.systemDefault())
                        ?.toLocalDateTime()
                        ?: LocalDateTime.now()
                else
                    LocalDateTime.now()
                savedStateHandle["account"] = transaction?.accountId
                    ?: appPreferenceAccessor.lastUsedAccountId.ifEmpty {
                        database.accountDao.firstOpenId()
                            ?: database.accountDao.first()?.id
                            ?: emptyGuid()
                    }
                savedStateHandle["amount"] = transaction?.amount ?: BigDecimal.ZERO
                if (transaction?.otherTransactionId != null) {
                    database.transactionDao[transaction.otherTransactionId!!]?.let {
                        savedStateHandle["other-amount"] = it.amount
                    }
                }
                savedStateHandle["category"] = transaction?.categoryId
                savedStateHandle["other-account"] = transaction?.otherTransactionId?.let {
                    database.transactionDao[it]?.accountId
                }
                savedStateHandle["receiver"] = transaction?.receiverId
                savedStateHandle["project"] = transaction?.projectId
                /// TODO: For edit-and-execute only
//                savedStateHandle["use-location"] =
//                    transactionPreferenceAccessor.useLocationByDefault
                savedStateHandle["confirmed"] = (transaction?.isConfirmed ?: false) && !duplicate
                savedStateHandle["memo"] = transaction?.memo?.removeLineBreaks() ?: ""
                savedStateHandle["number"] = if (!duplicate && transaction != null)
                    transaction.number ?: ""
                else
                    ""
                savedStateHandle["contact"] = transaction?.contact ?: ""
                if (transaction != null) {
                    val splits = database.transactionDao.getSplits(id)
                    val currency = database.currencyDao.getForAccount(transaction.accountId)
                        ?: Currency.UNKNOWN
                    currency.setPreserveDecimals(appPreferenceAccessor.preserveDecimals)
                    _splits.update { splits.map { splitDataModelFactory.from(it, currency) } }
                    savedStateHandle["tags"] = emptyList<String>()
                }
            }
        }

        viewModelScope.launch {
            combine(
                _scheduleType,
                _date,
                _payedCount,
                _repeatPeriod,
                _businessDaysOnly
            ) { type, date, count, period, businessDays ->
                val dt = Date.from(date.atZone(ZoneId.systemDefault()).toInstant())
                savedStateHandle["schedule-next-pay-date"] = type.getNextPayDate(
                    dt,
                    dt,
                    count,
                    period,
                    businessDays
                )
            }.collect {}
        }

        viewModelScope.launch {
            _date.collect {
                updateNextPayDate()
            }
        }
    }
}