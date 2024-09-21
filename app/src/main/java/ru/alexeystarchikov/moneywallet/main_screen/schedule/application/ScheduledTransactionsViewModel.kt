package ru.alexeystarchikov.moneywallet.main_screen.schedule.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdueCalculator
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.helpers.delete
import ru.alexeystarchikov.moneywallet.helpers.execute
import ru.alexeystarchikov.moneywallet.helpers.isNothingToExecute
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.helpers.skip
import ru.alexeystarchikov.moneywallet.helpers.updateHistory
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.ScheduleGroup
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ScheduledTransactionsViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: PreferenceAccessor,
    private val transactionPrefsAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor,
    private val overdueCalculator: ScheduleOverdueCalculator
) : ViewModel() {
    private val _notificationsFlow = MutableSharedFlow<Int>(0)
    private val _triggerFlow = merge(flowOf(1), _notificationsFlow)

    val schedules = combine(
        _triggerFlow.flatMapLatest { database.scheduledTransactionDao.getScheduleDetails() },
        database.currencyRateDao.latestRates().map { it.associateBy { i -> i.parentCurrencyId } },
        transactionPrefsAccessor.transactionTemplateFieldsFlow
    ) { data, rates, fields ->
        val dateFormat = SimpleDateFormat(
            transactionPrefsAccessor.dateFormat,
            Locale.getDefault()
        )
        val dateProvider: ((Date) -> String) = { dateFormat.format(it) }
        val currentYear = YearMonth.now().year
        val yearProvider: ((LocalDate) -> Int?) = {
            val yearValue = it.year
            if (yearValue != currentYear)
                yearValue
            else
                null
        }
        val dayMonthProvider: ((Date) -> LocalDate) = {
            it.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
//            val calendar = Calendar.getInstance(Locale.getDefault()).apply {
//                time = it
//            }
//
//            LocalDate.from(it)
//
//            LocalDate.of(
//                calendar[Calendar.YEAR],
//                calendar[Calendar.MONTH] + 1,
//                calendar[Calendar.DAY_OF_MONTH]
//            )
        }

        val today = LocalDate.now()
        val overdueProvider: ((LocalDate) -> ScheduleOverdue) = { overdueCalculator(today, it) }

        val hasReceiverField = fields.contains(TransactionTemplateFields.Receiver)
        val hasProjectField = fields.contains(TransactionTemplateFields.Project)
        val hasMemoField = fields.contains(TransactionTemplateFields.Memo)
        val hasTagsField = fields.contains(TransactionTemplateFields.Tags)

        data.map {
            it.currency.setPreserveDecimals(transactionPrefsAccessor.preserveDecimals)
            val rate = rates[it.currency.id]?.rate ?: 1.0

            ScheduleUiModel.from(
                it,
                currencyMultiplier = rate,
                dayMonthProvider,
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

    val scheduleGroups = combine(schedules, database.currencyRepo.mainCurrency)
    { scheduledTransactions, mainCurrency ->
        mainCurrency.setPreserveDecimals(transactionPrefsAccessor.preserveDecimals)
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.resetTime()
        val now = calendar.time
        val dayOfWeek = calendar[Calendar.DAY_OF_WEEK]
        val firstDayOfWeek = calendar.getActualMinimum(Calendar.DAY_OF_WEEK)
        var shift = 7 + (firstDayOfWeek - dayOfWeek)
        shift += 1 //!!! because of weeks numbers
        while (shift > 7) {
            shift -= 7
        }
        calendar.add(Calendar.DATE, shift)
        val week = calendar.time
        calendar.add(Calendar.DATE, -shift)
        calendar.add(Calendar.MONTH, 1)
        val monthCalendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendar.resetTime()
        monthCalendar[Calendar.YEAR] = calendar[Calendar.YEAR]
        monthCalendar[Calendar.MONTH] = calendar[Calendar.MONTH]
        monthCalendar[Calendar.DAY_OF_MONTH] = 1
        val month = monthCalendar.time

        scheduledTransactions
            .groupBy {
                if (it.date.value.before(now)) 1
                else if (it.date.value.before(week)) 2
                else if (it.date.value.before(month)) 3
                else 4
            }
            .map {
                val balanceValue = it.value.sumOf { i -> i.amount.value }
                val balanceText = mainCurrency.amountToText(balanceValue)
                when (it.key) {
                    1 -> ScheduleGroup.ExpiredGroup(balanceText, it.value.toImmutableList())
                    2 -> ScheduleGroup.ThisWeekGroup(balanceText, it.value.toImmutableList())
                    3 -> ScheduleGroup.ThisMonthGroup(balanceText, it.value.toImmutableList())
                    else -> ScheduleGroup.LaterGroup(balanceText, it.value.toImmutableList())
                }
            }
            .toImmutableList()
    }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    fun hasNoAccounts() = !database.accountDao.hasItems()

    fun needAskScheduleExecution() = preferenceAccessor.scheduledTransactionExecution

    fun execute(transactionId: UUID) {
        viewModelScope.launch {
            database.scheduledTransactionDao[transactionId]?.execute(
                database,
                memoProcessor,
                sync = true
            )
        }
    }

    fun skip(scheduleId: UUID) {
        database.runInTransaction {
            database.scheduledTransactionDao[scheduleId]?.let {
                skip(it, database.scheduledTransactionDao.getOther(scheduleId))
            }
        }
    }

    fun skip(transaction: ScheduledTransaction, otherTransaction: ScheduledTransaction?) {
        viewModelScope.launch {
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
    }

    fun postpone(id: UUID, date: Date) {
        database.runInTransaction {
            database.scheduledTransactionDao[id]?.let {
                postpone(it, database.scheduledTransactionDao.getOther(id), date)
            }
        }
    }

    fun postpone(
        transaction: ScheduledTransaction,
        otherTransaction: ScheduledTransaction?,
        date: Date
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

    fun delete(id: UUID) {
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
        nextPayDate: Date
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
    }
}
