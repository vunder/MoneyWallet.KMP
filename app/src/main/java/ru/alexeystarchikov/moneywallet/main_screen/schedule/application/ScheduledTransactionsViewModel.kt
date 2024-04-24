package ru.alexeystarchikov.moneywallet.main_screen.schedule.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.helpers.delete
import ru.alexeystarchikov.moneywallet.helpers.execute
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.isNothingToExecute
import ru.alexeystarchikov.moneywallet.helpers.skip
import ru.alexeystarchikov.moneywallet.helpers.updateHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ScheduledTransactionsViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: PreferenceAccessor,
    private val transactionPrefsAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor
) : ViewModel() {
    private val _notificationsFlow = MutableSharedFlow<Int>(0)
    private val _triggerFlow = merge(flowOf(1), _notificationsFlow)

    val mainCurrency = database.currencyRepo.mainCurrency
    val schedule = combine(
        database.scheduledTransactionDao.liveScheduleDetails(),
        database.scheduledTransactionDao.liveScheduleTransferDetails(),
        database.currencyRepo.observeAll,
        database.currencyRateDao.latestRates()
    ) { details, otherDetails, currencies, rates ->
        details.filter { it.otherTransaction != null }
            .forEach { item ->
                otherDetails.firstOrNull { o -> o.transaction.otherTransactionId == item.transaction.id }
                    ?.let { otherItem ->
                        item.otherAccount = otherItem.account
                        item.otherReceiver = otherItem.receiver
                        item.otherCategory = otherItem.category
                        item.otherProject = otherItem.project
                    }
            }
        val preserveDecimals = transactionPrefsAccessor.preserveDecimals
        currencies.forEach { it.setPreserveDecimals(preserveDecimals) }
        val mainCurrency = currencies.first { it.isMain }
        details.forEach { item ->
            item.currency =
                currencies.firstOrNull { it.id == item.account?.currencyId }
                    ?: mainCurrency
            item.rate =
                rates.firstOrNull { rate -> rate.parentCurrencyId == item.currency?.id }?.rate
                    ?: 1.0
        }

        details
    }
        .onEach {
            database.query(
                "SELECT ScheduleID, EXISTS(SELECT SplitID FROM ScheduledSplit WHERE ParentTransactionScheduleID=ScheduleID) FROM ScheduledTransaction WHERE Type<>0",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getUUID(0)
                    it.firstOrNull { item -> item.transaction.id == id }?.hasSplits =
                        cursor.getInt(1) > 0
                }
            }
        }

    val schedules = _triggerFlow
        .flatMapLatest { database.scheduledTransactionDao.getScheduleDetails() }
        .map { data ->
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
                val calendar = Calendar.getInstance(Locale.getDefault()).apply {
                    time = it
                }

                LocalDate.of(
                    calendar[Calendar.YEAR],
                    calendar[Calendar.MONTH] + 1,
                    calendar[Calendar.DAY_OF_MONTH]
                )
            }

            val fields = transactionPrefsAccessor.transactionTemplateFields
            val hasReceiverField = fields.contains(TransactionTemplateFields.Receiver)
            val hasProjectField = fields.contains(TransactionTemplateFields.Project)
            val hasMemoField = fields.contains(TransactionTemplateFields.Memo)

            data.map {
                it.currency.setPreserveDecimals(transactionPrefsAccessor.preserveDecimals)
                ScheduleUiModel.from(
                    it,
                    dayMonthProvider,
                    yearProvider,
                    dateProvider,
                    memoProcessor,
                    hasReceiver = hasReceiverField,
                    hasProject = hasProjectField,
                    hasMemo = hasMemoField
                )
            }
        }
        .map { it.toImmutableList() }

    fun hasNoAccounts() = !database.accountDao.hasItems()

    fun needAskScheduleExecution() = preferenceAccessor.scheduledTransactionExecution

    fun execute(transaction: ScheduledTransactionDetails) {
        viewModelScope.launch {
            transaction.transaction.execute(
                database,
                memoProcessor,
                sync = true
            )
        }
    }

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
        database.scheduledTransactionDao.getDetails(scheduleId)?.let { skip(it) }
    }

    fun skip(transaction: ScheduledTransactionDetails) {
        viewModelScope.launch {
            //Skipping item
            val scheduledSplits =
                database.scheduledTransactionDao.getSplits(transaction.transaction.id)
            transaction.transaction.skip(database, transaction.otherTransaction)
            //Updating history
            transaction.transaction.updateHistory(
                database,
                transaction.otherTransaction,
                scheduledSplits,
                ScheduleEditHistory.Skip,
                increaseTime = false
            )
            if (transaction.transaction.isNothingToExecute()) {
                transaction.transaction.updateHistory(
                    database,
                    transaction.otherTransaction,
                    scheduledSplits,
                    ScheduleEditHistory.NothingToExecute,
                    increaseTime = true
                )
            }
            GlobalBus.post(
                DataChangeNotification(
                    "ScheduledTransaction",
                    transaction.transaction
                )
            )
        }
    }

    fun postpone(id: UUID, date: Date) {
        database.scheduledTransactionDao.getDetails(id)?.let { postpone(it, date) }
    }

    fun postpone(transaction: ScheduledTransactionDetails, date: Date) {
        //Postponing item
        val scheduledSplits =
            database.scheduledTransactionDao.getSplits(transaction.transaction.id)
        postponeScheduledTransaction(
            transaction.transaction,
            transaction.otherTransaction,
            date
        )
        //Updating history
        transaction.transaction.updateHistory(
            database,
            transaction.otherTransaction,
            scheduledSplits,
            ScheduleEditHistory.Postpone,
            increaseTime = false
        )
        GlobalBus.post(
            DataChangeNotification(
                "ScheduledTransaction",
                transaction.transaction
            )
        )
    }

    fun delete(transaction: ScheduledTransactionDetails) {
        //Removing items
        val scheduledSplits =
            database.scheduledTransactionDao.getSplits(transaction.transaction.id)
        transaction.transaction.delete(database, transaction.otherTransaction)
        //Updating history
        transaction.transaction.updateHistory(
            database,
            transaction.otherTransaction,
            scheduledSplits,
            ScheduleEditHistory.Delete,
            increaseTime = false
        )
        GlobalBus.post(
            DataChangeNotification(
                "ScheduledTransaction",
                transaction.transaction
            )
        )
    }

    private fun postponeScheduledTransaction(
        model: ScheduledTransaction,
        otherModel: ScheduledTransaction?, nextPayDate: Date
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
