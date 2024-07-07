package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.getNextPayDate
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.Id
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory
import java.time.ZoneId
import java.util.Date
import java.util.UUID
import javax.inject.Inject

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
    val businessDaysOnly = _businessDaysOnly
    val executeAutomatically = _executeAutomatically
    val generateNumber = _generateNumber

    fun setScheduleType(value: ScheduleType) {
        savedStateHandle["schedule-type"] = value
        savedStateHandle["schedule-repeat-period"] = null
        savedStateHandle["schedule-repeat-count"] = null
        changed()
    }

    fun setRepeatCount(value: Int?) = savedStateHandle.set("schedule-repeat-count", value)
    fun setRepeatPeriod(value: Int?) = savedStateHandle.set("schedule-repeat-period", value)
    fun setBusinessDaysOnly(value: Boolean) = savedStateHandle.set("schedule-business-days-only", value)
    fun setExecuteAutomatically(value: Boolean) = savedStateHandle.set("schedule-execute-automatically", value)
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
            setUseLocation(false)

            launch {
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

            launch {
                _date.collect {
                    updateNextPayDate()
                }
            }
        }
    }
}