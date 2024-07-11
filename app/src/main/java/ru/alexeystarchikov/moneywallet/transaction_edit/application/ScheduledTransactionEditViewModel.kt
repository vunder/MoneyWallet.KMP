package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getNextPayDate
import ru.alexeystarchikov.moneywallet.helpers.ifEmpty
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNothingToExecute
import ru.alexeystarchikov.moneywallet.helpers.removeLineBreaks
import ru.alexeystarchikov.moneywallet.helpers.skip
import ru.alexeystarchikov.moneywallet.helpers.updateHistory
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.Id
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoServiceFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitState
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
    receiptInfoServiceFactory: ReceiptInfoServiceFactory,
    private val memoProcessor: MemoProcessor
) : TransactionEditViewModel1(
    savedStateHandle,
    database,
    transactionPreferenceAccessor,
    appPreferenceAccessor,
    locationObserver,
    categoryUiModelFactory,
    splitDataModelFactory,
    contactsReader,
    receiptInfoServiceFactory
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
    }

    fun scheduleRegularTransaction(value: UUID) {
        savedStateHandle["id"] = Id.ScheduleRegularTransaction(value)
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

    override fun save() {
        val mEditAndExecute = false
        val mTransactionId = (_id.value as? Id.ScheduledTransactionId)?.value ?: emptyGuid()

        database.runInTransaction {
            if (transactionPreferenceAccessor.autoCorrectAmount) {
                checkAutoCorrectAmount()
            }

            val transactionId = saveScheduledTransaction(mTransactionId, mEditAndExecute)
            saveScheduledSplits(transactionId)

            val id = if (mEditAndExecute) mTransactionId else transactionId
            val scheduledTransaction =
                database.scheduledTransactionDao[id] ?: return@runInTransaction
            val otherScheduledTransaction = database.scheduledTransactionDao.getOther(id)
            var scheduledSplits: MutableList<ScheduledSplit> = ArrayList()
            if (mEditAndExecute) {
                for ((_, amount1, projectId, categoryId, memo) in database.transactionDao.getSplits(
                    transactionId
                )) {
                    val scheduledSplit = ScheduledSplit()
                    scheduledSplit.amount = amount1
                    scheduledSplit.categoryId = categoryId
                    scheduledSplit.projectId = projectId
                    scheduledSplit.memo = memo
                    scheduledSplit.transactionId = mTransactionId
                    scheduledSplits.add(scheduledSplit)
                }
                scheduledTransaction.skip(database, otherScheduledTransaction)
            } else {
                scheduledSplits = database.scheduledTransactionDao.getSplits(id).toMutableList()
            }

            //Updating history
            val editMode = if (mEditAndExecute)
                ScheduleEditHistory.EditAndExecute
            else if (mTransactionId.isNotEmpty())
                ScheduleEditHistory.Edit
            else
                ScheduleEditHistory.Create
            if (mEditAndExecute) {
                database.transactionDao[transactionId]?.let { transaction ->
                    scheduledTransaction.accountId = transaction.accountId
                    scheduledTransaction.amount = transaction.amount
                    scheduledTransaction.memo = transaction.memo
                    scheduledTransaction.contact = transaction.contact
                    scheduledTransaction.receiverId = transaction.receiverId
                    scheduledTransaction.categoryId = transaction.categoryId
                    scheduledTransaction.projectId = transaction.projectId
                    scheduledTransaction.isConfirmed = transaction.isConfirmed
                    scheduledTransaction.number = transaction.number
                    if (otherScheduledTransaction != null && transaction.otherTransactionId != null)
                        database.transactionDao[transaction.otherTransactionId!!]?.let { otherTransaction ->
                            otherScheduledTransaction.accountId = otherTransaction.accountId
                            otherScheduledTransaction.amount = otherTransaction.amount
                            otherScheduledTransaction.memo = otherTransaction.memo
                            otherScheduledTransaction.contact = otherTransaction.contact
                            otherScheduledTransaction.receiverId = otherTransaction.receiverId
                            otherScheduledTransaction.categoryId = otherTransaction.categoryId
                            otherScheduledTransaction.projectId = otherTransaction.projectId
                            otherScheduledTransaction.isConfirmed = otherTransaction.isConfirmed
                            otherScheduledTransaction.number = otherTransaction.number
                        }
                }
            }
            scheduledTransaction.updateHistory(
                database,
                otherScheduledTransaction,
                scheduledSplits,
                editMode,
                increaseTime = false
            )
            if (mEditAndExecute && scheduledTransaction.isNothingToExecute()) {
                scheduledTransaction.updateHistory(
                    database,
                    otherScheduledTransaction,
                    scheduledSplits,
                    ScheduleEditHistory.NothingToExecute,
                    increaseTime = true
                )
            }
        }
        discardChanges()
    }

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

    private fun saveScheduledTransaction(id: UUID, editAndExecute: Boolean): UUID {
        val scheduledTransaction = if (id.isNotEmpty() && !editAndExecute)
            database.scheduledTransactionDao[id]
        else
            ScheduledTransaction()
        scheduledTransaction!!.receiverId = _receiverId.value
        scheduledTransaction.date = date.value.value
        scheduledTransaction.accountId = _accountId.value
        scheduledTransaction.amount = amount
        scheduledTransaction.categoryId = _categoryId.value
        scheduledTransaction.projectId = _projectId.value
        scheduledTransaction.isConfirmed = _confirmed.value
        scheduledTransaction.number = _number.value.trim { it <= ' ' }.ifBlank { null }
        scheduledTransaction.memo = _memo.value.trim { it <= ' ' }.ifBlank { null }
        scheduledTransaction.contact = _contact.value.trim { it <= ' ' }.ifBlank { null }
        if (_otherAccountId.value == null) {
            scheduledTransaction.otherTransactionId = null
        }
        if (scheduledTransaction.id.isNotEmpty()) {
            val oldTransaction = database.scheduledTransactionDao[id]
            if (oldTransaction!!.otherTransactionId != null) {
                //Edited transfer - need to update other account balance
                if (scheduledTransaction.otherTransactionId == null) {
                    //removing transaction when changing transfer to transaction
                    val oldOtherTransaction =
                        database.scheduledTransactionDao[oldTransaction.otherTransactionId!!]
                    if (oldOtherTransaction != null) {
                        oldOtherTransaction.otherTransactionId =
                            null //preventing removal of initial transaction
                        database.scheduledTransactionDao.remove(oldOtherTransaction)
                    }
                    oldTransaction.otherTransactionId = null
                    database.scheduledTransactionDao.update(oldTransaction)
                }
            }
        }
        var otherScheduledTransaction: ScheduledTransaction? = null
        if (_otherAccountId.value != null) {
            otherScheduledTransaction =
                if (id.isNotEmpty() && !editAndExecute)
                    database.scheduledTransactionDao.getOther(id) ?: ScheduledTransaction()
                else
                    ScheduledTransaction()
            otherScheduledTransaction.type = ScheduleType.None
            otherScheduledTransaction.receiverId = _receiverId.value
            otherScheduledTransaction.date = date.value.value
            otherScheduledTransaction.accountId = _otherAccountId.value!!
            if (isCurrencyTransfer) {
                val otherAmount = (_otherAmount.value ?: amount).abs()
                    .multiply(BigDecimal.valueOf(amount.negate().signum().toLong()))
                otherScheduledTransaction.amount = otherAmount
            } else {
                otherScheduledTransaction.amount = amount.negate()
            }
            otherScheduledTransaction.categoryId = null
            otherScheduledTransaction.projectId = _projectId.value
            otherScheduledTransaction.isConfirmed = _confirmed.value
            otherScheduledTransaction.memo = _memo.value.trim { it <= ' ' }.ifBlank { null }
            otherScheduledTransaction.contact = _contact.value.trim { it <= ' ' }.ifBlank { null }
        }
        //Saving transaction
        if (scheduledTransaction.id.isNotEmpty()) {
            database.scheduledTransactionDao.update(scheduledTransaction)
        } else {
            database.scheduledTransactionDao.add(scheduledTransaction)
        }
        //Saving other transaction
        if (otherScheduledTransaction != null) {
            if (otherScheduledTransaction.id.isNotEmpty()) {
                database.scheduledTransactionDao.update(otherScheduledTransaction)
            } else {
                // Created new other transaction, making link
                otherScheduledTransaction.otherTransactionId = scheduledTransaction.id
                database.scheduledTransactionDao.add(otherScheduledTransaction)
                scheduledTransaction.otherTransactionId = otherScheduledTransaction.id
                database.scheduledTransactionDao.update(scheduledTransaction)
            }
        }
        scheduledTransaction.type = _scheduleType.value
        scheduledTransaction.repeatPeriod = _repeatPeriod.value
        scheduledTransaction.repeatCount = _repeatCount.value
        scheduledTransaction.nextPayDate =
            savedStateHandle.get<Date>("schedule-next-pay-date") ?: date.value.value
        scheduledTransaction.payedCount = _payedCount.value
        scheduledTransaction.isBusinessDaysOnly = _businessDaysOnly.value
        scheduledTransaction.isExecuteAutomatically = _executeAutomatically.value
        scheduledTransaction.isGenerateNumber = _generateNumber.value
        database.scheduledTransactionDao.update(scheduledTransaction)
        if (scheduledTransaction.otherTransactionId != null && otherScheduledTransaction != null) {
            otherScheduledTransaction.type = ScheduleType.None
            otherScheduledTransaction.repeatPeriod = scheduledTransaction.repeatPeriod
            otherScheduledTransaction.repeatCount = scheduledTransaction.repeatCount
            otherScheduledTransaction.nextPayDate = scheduledTransaction.nextPayDate
            otherScheduledTransaction.payedCount = scheduledTransaction.payedCount
            otherScheduledTransaction.isBusinessDaysOnly = scheduledTransaction.isBusinessDaysOnly
            otherScheduledTransaction.isExecuteAutomatically =
                scheduledTransaction.isExecuteAutomatically
            otherScheduledTransaction.isGenerateNumber = scheduledTransaction.isGenerateNumber
            database.scheduledTransactionDao.update(otherScheduledTransaction)
        }
        GlobalBus.post(DataChangeNotification("ScheduledTransaction", scheduledTransaction))
        if (otherScheduledTransaction != null) {
            GlobalBus.post(
                DataChangeNotification(
                    "ScheduledTransaction",
                    otherScheduledTransaction
                )
            )
        }
        return scheduledTransaction.id
    }

    private fun saveScheduledSplits(transactionId: UUID) {
        val dao = database.scheduledTransactionDao
        for (split in _splits.value) {
            val entity = when (split.state) {
                SplitState.Add -> {
                    ScheduledSplit(
                        amount = split.item.amount.value,
                        projectId = split.item.project?.id,
                        categoryId = if (split.item.category !is CategoryUiModel.Empty) split.item.category.id else null,
                        memo = split.item.memo.trim { it <= ' ' }.ifBlank { null },
                        transactionId = transactionId
                    ).apply { dao.add(this) }
                }

                SplitState.Edit ->
                    dao.getSplit(split.item.id)?.let { entity ->
                        entity.amount = split.item.amount.value
                        entity.projectId = split.item.project?.id
                        entity.categoryId = if (split.item.category !is CategoryUiModel.Empty)
                            split.item.category.id
                        else
                            null
                        entity.memo = split.item.memo.trim { it <= ' ' }.ifBlank { null }
                        dao.update(entity)
                        entity
                    }

                SplitState.Delete ->
                    dao.getSplit(split.item.id)?.let { entity ->
                        dao.remove(entity)
                        entity
                    }

                else -> null
            }
            entity?.let { GlobalBus.post(DataChangeNotification("ScheduledSplit", it)) }
        }
    }

    private fun fillFieldsFromScheduledTransaction(transaction: ScheduledTransaction?, duplicate: Boolean) {
        if (_accountId.value.isEmpty()) {
            savedStateHandle["account"] = transaction?.accountId
                ?: appPreferenceAccessor.lastUsedAccountId.ifEmpty {
                    database.accountDao.firstOpenId()
                        ?: database.accountDao.first()?.id
                        ?: emptyGuid()
                }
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
            val splits = database.scheduledTransactionDao.getSplits(transaction.id)
            val currency = database.currencyDao.getForAccount(transaction.accountId)
                ?: Currency.UNKNOWN
            currency.setPreserveDecimals(appPreferenceAccessor.preserveDecimals)
            _splits.update {
                splits.map {
                    splitDataModelFactory.from(
                        it,
                        currency,
                        if (duplicate) SplitState.Add else SplitState.NoChanges
                    )
                }
            }
            savedStateHandle["tags"] = emptyList<String>()
        }
    }

    private fun fillScheduleFields(transaction: ScheduledTransaction?) {
        savedStateHandle["schedule-type"] = transaction?.type ?: ScheduleType.Once
        savedStateHandle["schedule-repeat-period"] = transaction?.repeatPeriod
        savedStateHandle["schedule-repeat-count"] = transaction?.repeatCount
        savedStateHandle["schedule-payed-count"] = transaction?.payedCount ?: 0
        savedStateHandle["schedule-business-days-only"] = transaction?.isBusinessDaysOnly ?: false
        savedStateHandle["schedule-execute-automatically"] =
            transaction?.isExecuteAutomatically ?: false
        savedStateHandle["schedule-generate-number"] = transaction?.isGenerateNumber ?: false
        savedStateHandle["schedule-next-pay-date"] = transaction?.nextPayDate ?: Date()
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

                fillFieldsFromScheduledTransaction(transaction, duplicate)
                // Schedule parameters
                fillScheduleFields(if (duplicate) null else transaction)
            }
        }

        viewModelScope.launch {
            _id.filter { it is Id.ScheduleRegularTransaction && it.value.isNotEmpty() }
                .map { (it as Id.ScheduleRegularTransaction).value }
                .collect { id ->
                    val transaction = database.transactionDao.getFlow(id).first()

                    savedStateHandle["date"] = LocalDateTime.now()

                    fillFieldsFromTransaction(transaction, true)
                    savedStateHandle["use-location"] = false
                    savedStateHandle["number"] = ""
                    savedStateHandle["tags"] = emptyList<String>()
                    // Schedule parameters
                    fillScheduleFields(null)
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