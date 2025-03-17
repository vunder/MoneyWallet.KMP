package ru.alexeystarchikov.moneywallet.main_screen.schedule.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ConfirmationsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdueCalculator
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.delete
import ru.alexeystarchikov.moneywallet.helpers.execute
import ru.alexeystarchikov.moneywallet.helpers.fromEpochMilliseconds
import ru.alexeystarchikov.moneywallet.helpers.isNothingToExecute
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.helpers.skip
import ru.alexeystarchikov.moneywallet.helpers.updateHistory
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.ScheduleGroup
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import java.util.Calendar
import java.util.Locale
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduledTransactionsViewModel(
    private val database: MoneyWalletDatabase,
    confirmationsPreferenceAccessor: ConfirmationsPreferenceAccessor,
    private val transactionPrefsAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor,
    private val overdueCalculator: ScheduleOverdueCalculator
) : ViewModel() {
    private val _notificationsFlow = MutableSharedFlow<Int>(0)
    private val _triggerFlow = merge(flowOf(1), _notificationsFlow)
    private var _needAskScheduleExecution = true

    val schedules = combine(
        _triggerFlow
            .flatMapLatest { database.scheduledTransactionDao.getScheduleDetails() }
            .flatMapLatest { list ->
                transactionPrefsAccessor.preserveDecimalsFlow.map { preserveDecimals ->
                    list.forEach { it.currency.setPreserveDecimals(preserveDecimals) }
                    list
                }
            },
        database.currencyRateDao.latestRates().map { it.associateBy { i -> i.parentCurrencyId } },
        transactionPrefsAccessor.transactionTemplateFieldsFlow,
        transactionPrefsAccessor.dateFormatFlow
    ) { data, rates, fields, dateFormat ->
        val localDateFormat = LocalDateTime.Format { byUnicodePattern(dateFormat) }
        val dateProvider: ((LocalDateTime) -> String) = { it.format(localDateFormat) }
        val currentYear = currentLocalDateTime().year
        val yearProvider: ((LocalDateTime) -> Int?) = {
            val yearValue = it.year
            if (yearValue != currentYear)
                yearValue
            else
                null
        }

        val today = currentLocalDateTime().date
        val overdueProvider: ((LocalDate) -> ScheduleOverdue) = { overdueCalculator(today, it) }

        val hasReceiverField = fields.contains(TransactionTemplateFields.Receiver)
        val hasProjectField = fields.contains(TransactionTemplateFields.Project)
        val hasMemoField = fields.contains(TransactionTemplateFields.Memo)
        val hasTagsField = fields.contains(TransactionTemplateFields.Tags)

        data.map {
            val rate = rates[it.currency.id]?.rate ?: 1.0

            ScheduleUiModel.from(
                it,
                currencyMultiplier = rate,
                yearProvider,
                dateProvider,
                overdueProvider,
                memoProcessor,
                hasReceiver = hasReceiverField,
                hasProject = hasProjectField,
                hasMemo = hasMemoField,
                hasTags = hasTagsField
            )
        }
    }
        .map { it.toImmutableList() }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    val scheduleGroups = combine(
        schedules,
        database.currencyRepo.mainCurrency.flatMapLatest { currency ->
            transactionPrefsAccessor.preserveDecimalsFlow.map { preserveDecimals ->
                currency.setPreserveDecimals(preserveDecimals)
                currency
            }
        }
    ) { scheduledTransactions, mainCurrency ->
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.resetTime()
        val now = currentLocalDateTime().date
        val dayOfWeek = calendar[Calendar.DAY_OF_WEEK]
        val firstDayOfWeek = calendar.getActualMinimum(Calendar.DAY_OF_WEEK)
        var shift = 7 + (firstDayOfWeek - dayOfWeek)
        shift += 1 //!!! because of weeks numbers
        while (shift > 7) {
            shift -= 7
        }
        calendar.add(Calendar.DATE, shift)
        val week = LocalDateTime.fromEpochMilliseconds(calendar.timeInMillis)
        calendar.add(Calendar.DATE, -shift)
        calendar.add(Calendar.MONTH, 1)
        val monthCalendar = Calendar.getInstance(java.util.TimeZone.getDefault())
        calendar.resetTime()
        monthCalendar[Calendar.YEAR] = calendar[Calendar.YEAR]
        monthCalendar[Calendar.MONTH] = calendar[Calendar.MONTH]
        monthCalendar[Calendar.DAY_OF_MONTH] = 1
//        currentLocalDateTime().date
        val month = now
            .minus(now.dayOfMonth - 1, DateTimeUnit.DAY)
            .plus(1, DateTimeUnit.MONTH)

        val nextMonth = month.plus(1, DateTimeUnit.MONTH)

        scheduledTransactions
            .groupBy {
                if (it.date.value.date < now) 1
                else if (it.date.value < week) 2
                else if (it.date.value.date < month) 3
                else if (it.date.value.date < nextMonth) 4
                else 5
            }
            .map {
                val balanceValue = it.value.sumOf { i -> i.amount.value }
                val balanceText = mainCurrency.amountToText(balanceValue)
                when (it.key) {
                    1 -> ScheduleGroup.ExpiredGroup(balanceText, it.value.toImmutableList())
                    2 -> ScheduleGroup.ThisWeekGroup(balanceText, it.value.toImmutableList())
                    3 -> ScheduleGroup.ThisMonthGroup(balanceText, it.value.toImmutableList())
                    4 -> ScheduleGroup.NextMonthGroup(balanceText, it.value.toImmutableList())
                    else -> ScheduleGroup.LaterGroup(balanceText, it.value.toImmutableList())
                }
            }
            .toImmutableList()
    }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    val noAccountsFlow = database.accountRepo.all.map { it.isEmpty() }

    fun needAskScheduleExecution() = _needAskScheduleExecution

    fun execute(transactionId: Uuid) {
        viewModelScope.launch {
            database.scheduledTransactionDao[transactionId]?.execute(
                database,
                memoProcessor,
                sync = true
            )
        }
    }

    fun skip(scheduleId: Uuid) = viewModelScope.launch(Dispatchers.IO + SupervisorJob()) {
        database.runInTransaction {
            database.scheduledTransactionDao[scheduleId]?.let {
                skip(it, database.scheduledTransactionDao.getOther(scheduleId))
            }
        }
    }

    fun skip(transaction: ScheduledTransaction, otherTransaction: ScheduledTransaction?) =
        viewModelScope.launch(Dispatchers.IO + SupervisorJob()) {
            //Skipping item
            val scheduledSplits = database.scheduledTransactionDao.getSplits(transaction.id)
            val scheduledTags = database.tagDao.getScheduledTags(transaction.id)
            transaction.skip(database, otherTransaction)
            //Updating history
            transaction.updateHistory(
                database,
                otherTransaction,
                scheduledSplits,
                scheduledTags,
                ScheduleEditHistory.Skip,
                increaseTime = false
            )
            if (transaction.isNothingToExecute()) {
                transaction.updateHistory(
                    database,
                    otherTransaction,
                    scheduledSplits,
                    scheduledTags,
                    ScheduleEditHistory.NothingToExecute,
                    increaseTime = true
                )
            }
            GlobalBus.post(
                DataChangeNotification(
                    "ScheduledTransaction",
                    transaction
                )
            )
        }

    fun postpone(id: Uuid, date: LocalDateTime) =
        viewModelScope.launch(Dispatchers.IO + SupervisorJob()) {
            database.runInTransaction {
                database.scheduledTransactionDao[id]?.let {
                    postpone(it, database.scheduledTransactionDao.getOther(id), date)
                }
            }
        }

    private suspend fun postpone(
        transaction: ScheduledTransaction,
        otherTransaction: ScheduledTransaction?,
        date: LocalDateTime
    ) {
        //Postponing item
        val scheduledSplits = database.scheduledTransactionDao.getSplits(transaction.id)
        val scheduledTags = database.tagDao.getScheduledTags(transaction.id)
        postponeScheduledTransaction(transaction, otherTransaction, date)
        //Updating history
        transaction.updateHistory(
            database,
            otherTransaction,
            scheduledSplits,
            scheduledTags,
            ScheduleEditHistory.Postpone,
            increaseTime = false
        )
        GlobalBus.post(
            DataChangeNotification(
                "ScheduledTransaction",
                transaction
            )
        )
    }

    fun delete(id: Uuid) {
        viewModelScope.launch {
            database.scheduledTransactionDao.getItem(id)?.let { transaction ->
                val otherTransaction = database.scheduledTransactionDao.getOther(id)
                //Removing items
                val scheduledSplits = database.scheduledTransactionDao.getSplits(id)
                val scheduledTags = database.tagDao.getScheduledTags(transaction.id)
                transaction.delete(database, otherTransaction)
                //Updating history
                transaction.updateHistory(
                    database,
                    otherTransaction,
                    scheduledSplits,
                    scheduledTags,
                    ScheduleEditHistory.Delete,
                    increaseTime = false
                )
                GlobalBus.post(
                    DataChangeNotification(
                        "ScheduledTransaction",
                        transaction
                    )
                )
            }
        }
    }

    private fun postponeScheduledTransaction(
        model: ScheduledTransaction,
        otherModel: ScheduledTransaction?,
        nextPayDate: LocalDateTime
    ) {
        val dao = database.scheduledTransactionDao
        model.nextPayDate = nextPayDate
        dao.update(model)
        if (otherModel != null) {
            otherModel.nextPayDate = nextPayDate
            dao.update(otherModel)
        }
    }

    init {
        EventsReceiver()
//            .bindLifecycle(this)
            .subscribe<SyncNotification> {
                if (it.tableName == "ScheduledTransaction")
                    _notificationsFlow.emit(1)
            }
        viewModelScope.launch {
            confirmationsPreferenceAccessor.scheduledTransactionExecutionFlow.collect {
                _needAskScheduleExecution = it
            }
        }
    }
}
