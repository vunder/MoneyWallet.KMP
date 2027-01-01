package ru.alexeystarchikov.moneywallet.main_screen.schedule.application

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.uuid.Uuid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format
import kotlinx.datetime.format.DateTimeFormat
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.plus
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ConfirmationsPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdueCalculator
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.sumBigDecimal
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.delete
import ru.alexeystarchikov.moneywallet.helpers.execute
import ru.alexeystarchikov.moneywallet.helpers.getNextPayDate
import ru.alexeystarchikov.moneywallet.helpers.isNothingToExecute
import ru.alexeystarchikov.moneywallet.helpers.skip
import ru.alexeystarchikov.moneywallet.helpers.updateHistory
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextDaysRow
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextSevenDays
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextSevenDaysUiState
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.ScheduleGroup
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.SchedulePlan
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.ScheduleSummary
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.ScheduleTabUiState
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SqlTableNotification
import ru.alexeystarchikov.moneywallet.toImmutableList

@Immutable
@OptIn(ExperimentalCoroutinesApi::class, FormatStringsInDatetimeFormats::class)
class ScheduledTransactionsViewModel(
    private val database: IMoneyWalletDatabase,
    confirmationsPreferenceAccessor: ConfirmationsPreferenceAccessor,
    private val transactionPrefsAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor,
    private val overdueCalculator: ScheduleOverdueCalculator,
    private val timeService: TimeService,
    private val platform: Platform
) : ViewModel() {
    private val _notificationsFlow = MutableStateFlow(0)
    private var _needAskScheduleExecution = true

    /**
     * Plain list of scheduled transactions
     */
    val schedulesSource = combine(
        _notificationsFlow.flatMapLatest { database.scheduledTransactionDao.getScheduleDetails() },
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
        val preserveDecimals = transactionPrefsAccessor.preserveDecimalsFlow.first()

        data
            .map {
                val rate = rates[it.currency.id]?.rate ?: 1.0

                ScheduleUiModel.from(
                    it,
                    it.transaction.amount.formatWith(platform, it.currency, preserveDecimals),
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
            .toImmutableList()
    }

    /**
     * Next 7 days widget (#86): every occurrence from today to today+6 plus overdue schedules; sums in the main currency, transfers excluded.
     */
    val nextSevenDaysSource = combine(
        _notificationsFlow.flatMapLatest { database.scheduledTransactionDao.getScheduleDetails() },
        schedulesSource,
        database.currencyRepo.mainCurrency,
        transactionPrefsAccessor.preserveDecimalsFlow,
        transactionPrefsAccessor.dateFormatFlow
    ) { details, models, mainCurrency, preserveDecimals, dateFormat ->
        val today = timeService.getLocalDate()
        val byId = models.associateBy { it.id }
        val plan = NextSevenDays.plan(today, planEntries(details, byId.keys), currentLocalDateTime())
        val localDateFormat = LocalDateTime.Format { byUnicodePattern(dateFormat) }
        fun row(id: Uuid, date: LocalDateTime, isNearest: Boolean, missed: Int = 0): NextDaysRow {
            return NextDaysRow(byId.getValue(id).onDate(date, today, localDateFormat), isNearest, missed)
        }
        fun NextDaysRow.counted() = model.amount !is Amount.TransferAmount
        val overdue = plan.overdue.map { row(it.scheduleId, it.date, it.isNearest, missed = it.missed) }
        val upcoming = plan.upcoming.map { row(it.scheduleId, it.date, it.isNearest) }
        val overdueTotal = overdue.filter { it.counted() }
            .fold(BigDecimal.ZERO) { a, r -> a + r.model.amount.value * BigDecimal.fromInt(r.missed) }
        val total = upcoming.filter { it.counted() }.fold(BigDecimal.ZERO) { a, r -> a + r.model.amount.value }
        NextSevenDaysUiState(
            overdue = overdue.toImmutableList(),
            upcoming = upcoming.toImmutableList(),
            overdueTotal = overdueTotal,
            overdueTotalText = overdueTotal.formatWith(platform, mainCurrency, preserveDecimals),
            total = total,
            totalText = total.formatWith(platform, mainCurrency, preserveDecimals)
        )
    }

    /**
     * Cached Next 7 days state
     */
    val nextSevenDays = nextSevenDaysSource
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NextSevenDaysUiState.Empty)

    /**
     * Cached plain list of scheduled transactions
     */
    val schedules = schedulesSource
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    /**
     * Schedule tab (#211): groups of [SchedulePlan] rows and what is left this month; sums in the main currency,
     * transfers excluded
     */
    val scheduleTabSource = combine(
        _notificationsFlow.flatMapLatest { database.scheduledTransactionDao.getScheduleDetails() },
        schedulesSource,
        database.currencyRepo.mainCurrency,
        transactionPrefsAccessor.preserveDecimalsFlow,
        transactionPrefsAccessor.dateFormatFlow
    ) { details, models, mainCurrency, preserveDecimals, dateFormat ->
        val today = timeService.getLocalDate()
        val modelsById = models.associateBy { it.id }
        val detailsById = details.associateBy { it.transaction.id }
        val localDateFormat = LocalDateTime.Format { byUnicodePattern(dateFormat) }
        fun BigDecimal.text() = formatWith(platform, mainCurrency, preserveDecimals)

        val rows = SchedulePlan
            .plan(today, platform.firstDayOfWeek, planEntries(details, modelsById.keys))
            .map { planned ->
                val item = detailsById.getValue(planned.scheduleId)
                val model = modelsById.getValue(planned.scheduleId)
                planned to NextDaysRow(
                    model = model.onDate(planned.date, today, localDateFormat).copy(
                        // The memo template may contain the date of the payment
                        memo = model.memo?.let { memoProcessor.processTemplates(item.transaction.memo, planned.date) }
                    ),
                    isNearest = planned.isNearest,
                    missed = if (planned.group == SchedulePlan.Group.Expired) planned.occurrences else 0
                )
            }

        fun List<Pair<SchedulePlan.Row, NextDaysRow>>.sums() = this
            .filter { (_, row) -> row.model.amount !is Amount.TransferAmount }
            .map { (planned, row) -> row.model.amount.value * BigDecimal.fromInt(planned.occurrences) }

        val (goingOut, comingIn) = rows
            .filter { (planned, _) -> planned.isThisMonth }
            .sums()
            .partition { it < BigDecimal.ZERO }
            .let { (negative, positive) -> negative.sumBigDecimal { it }.abs() to positive.sumBigDecimal { it } }

        ScheduleTabUiState(
            today = today,
            summary = ScheduleSummary(
                net = (comingIn - goingOut).text(),
                comingIn = comingIn.text(),
                goingOut = goingOut.text()
            ),
            groups = rows
                .groupBy { (planned, _) -> planned.group }
                .map { (group, groupRows) ->
                    val total = groupRows.sums().sumBigDecimal { it }
                    val balance = if (total > BigDecimal.ZERO) "+" + total.text() else total.text()
                    val items = groupRows.map { (_, row) -> row }.toImmutableList()
                    when (group) {
                        SchedulePlan.Group.Expired -> ScheduleGroup.ExpiredGroup(balance, items)
                        SchedulePlan.Group.ThisWeek -> ScheduleGroup.ThisWeekGroup(balance, items)
                        SchedulePlan.Group.ThisMonth -> ScheduleGroup.ThisMonthGroup(balance, items)
                        SchedulePlan.Group.NextMonth -> ScheduleGroup.NextMonthGroup(balance, items)
                        SchedulePlan.Group.Later -> ScheduleGroup.LaterGroup(balance, items)
                    }
                }
                .toImmutableList()
        )
    }

    /**
     * Cached schedule tab, null until it is loaded
     */
    val scheduleTab = scheduleTabSource
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    private suspend fun planEntries(details: List<ScheduleDetails>, ids: Set<Uuid>) = details
        .filter { it.transaction.id in ids }
        .map {
            NextSevenDays.Entry(
                it.transaction,
                database.historyScheduledTransactionDao.getLastHistory(it.transaction.id).first()?.nextPayDate
            )
        }

    private fun ScheduleUiModel.onDate(
        date: LocalDateTime,
        today: LocalDate,
        format: DateTimeFormat<LocalDateTime>
    ) = copy(
        date = TransactionDate(
            year = date.year.takeIf { it != today.year },
            dateText = date.format(format),
            timeText = "",
            value = date
        ),
        overdueType = overdueCalculator(today, date.date)
    )

    val noAccountsFlow = database.accountRepo.all.map { it.isEmpty() }

    /**
     * Regroups schedules for the current day: the app may be resumed on another one
     */
    fun refresh() {
        _notificationsFlow.update { it + 1 }
    }

    fun needAskScheduleExecution() = _needAskScheduleExecution

    fun execute(transactionId: Uuid) {
        viewModelScope.launch {
            database.scheduledTransactionDao.get(transactionId)?.execute(
                database,
                memoProcessor,
                sync = true
            )
        }
    }

    suspend fun getNextPayDate(scheduleId: Uuid, skipCount: Int): String {
        val schedule = database.scheduledTransactionDao.get(scheduleId) ?: return ""
        (1..skipCount).forEach { _ ->
            ++schedule.payedCount
            schedule.nextPayDate = schedule.getNextPayDate()
        }
        return schedule.nextPayDate.date.toString()
    }

    fun skip(scheduleId: Uuid, skipCount: Int) =
        viewModelScope.launch(Dispatchers.IO) {
            database.runInTransaction {
                database.scheduledTransactionDao.get(scheduleId)?.let {
                    skip(it, database.scheduledTransactionDao.getOther(scheduleId), skipCount)
                }
            }
        }

    private suspend fun skip(
        transaction: ScheduledTransaction,
        otherTransaction: ScheduledTransaction?,
        skipCount: Int
    ) {
        //Skipping item
        val scheduledSplits = database.scheduledTransactionDao.getSplits(transaction.id)
        val scheduledTags = database.tagDao.getScheduledTags(transaction.id)
        var i = 0
        while (i++ < skipCount) {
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
                break
            }
        }
        GlobalBus.post(
            DataChangeNotification(
                "ScheduledTransaction",
                transaction
            )
        )
    }

    fun postpone(id: Uuid, date: LocalDateTime) =
        viewModelScope.launch(Dispatchers.IO) {
            database.runInTransaction {
                database.scheduledTransactionDao.get(id)?.let {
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

    fun delete(id: Uuid) = viewModelScope.launch(Dispatchers.IO) {
        database.scheduledTransactionDao.get(id)?.let { transaction ->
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

    private suspend fun postponeScheduledTransaction(
        model: ScheduledTransaction,
        otherModel: ScheduledTransaction?,
        nextPayDate: LocalDateTime
    ) {
        model.nextPayDate = nextPayDate
        database.scheduledTransactionDao.update(model)
        if (otherModel != null) {
            otherModel.nextPayDate = nextPayDate
            database.scheduledTransactionDao.update(otherModel)
        }
    }

    init {
        EventsReceiver()
//            .bindLifecycle(this)
            .subscribe<SqlTableNotification> { event ->
                if (event.tableName == "ScheduledTransaction")
                    _notificationsFlow.update { it + 1 }
            }
        viewModelScope.launch {
            confirmationsPreferenceAccessor.scheduledTransactionExecutionFlow.collect {
                _needAskScheduleExecution = it
            }
        }
    }
}
