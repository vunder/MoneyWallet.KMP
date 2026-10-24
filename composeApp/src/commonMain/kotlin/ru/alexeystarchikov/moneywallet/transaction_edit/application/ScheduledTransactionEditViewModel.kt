package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.convertToString
import ru.alexeystarchikov.moneywallet.extensions.encodeTags
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getNextPayDate
import ru.alexeystarchikov.moneywallet.helpers.ifNullOrEmpty
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.removeLineBreaks
import ru.alexeystarchikov.moneywallet.helpers.updateHistory
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.Id
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ReceiptInfoServiceFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.convert
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.toId
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduledTransactionEditViewModel(
    savedStateHandle: SavedStateHandle,
    database: IMoneyWalletDatabase,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
    appPreferenceAccessor: ApplicationPreferenceAccessor,
    locationObserver: LocationObserver,
    categoryUiModelFactory: CategoryUiModelFactory,
    splitDataModelFactory: SplitDataModelFactory,
    contactsReader: SystemContactsProvider,
    platform: Platform,
    receiptInfoServiceFactory: ReceiptInfoServiceFactory,
    memoProcessor: MemoProcessor,
    fileManager: FileManager,
    crashLogger: CrashLogger
) : TransactionEditViewModel(
    savedStateHandle,
    database,
    transactionPreferenceAccessor,
    appPreferenceAccessor,
    locationObserver,
    categoryUiModelFactory,
    splitDataModelFactory,
    contactsReader,
    platform,
    receiptInfoServiceFactory,
    memoProcessor,
    fileManager,
    crashLogger
) {
    private val _scheduleType =
        savedStateHandle.getStateFlow("schedule-type", ScheduleType.Once.name)
    private val _repeatPeriod = savedStateHandle.getStateFlow<Int?>("schedule-repeat-period", null)
    private val _repeatCount = savedStateHandle.getStateFlow<Int?>("schedule-repeat-count", null)
    private val _payedCount = savedStateHandle.getStateFlow("schedule-payed-count", 0)
    private val _businessDaysOnly =
        savedStateHandle.getStateFlow("schedule-business-days-only", false)
    private val _executeAutomatically =
        savedStateHandle.getStateFlow("schedule-execute-automatically", false)
    private val _generateNumber = savedStateHandle.getStateFlow("schedule-generate-number", false)

    override fun setId(value: Uuid) {
        savedStateHandle["id"] = Id.ScheduledTransactionId(value).convert()
    }

    fun scheduleRegularTransaction(value: Uuid) {
        savedStateHandle["id"] = Id.ScheduleRegularTransaction(value).convert()
    }

    val scheduleType = _scheduleType.map { ScheduleType.valueOf(it) }
    val repeatCount = _repeatCount
    val repeatPeriod = _repeatPeriod
    val daysOfWeek = _scheduleType
        .map { ScheduleType.valueOf(it) }
        .filter { it == ScheduleType.EveryDaysOfWeek }
        .flatMapLatest { _repeatPeriod.filterNotNull() }
        .map { period ->
            (0..6)
                .map {
                    val shift = 1 shl it
                    if (period and shift != 0)
                        it
                    else
                        -1
                }
                .filter { it >= 0 }
                .toImmutableList()
        }
    val dayOfWeek = _scheduleType
        .map { ScheduleType.valueOf(it) }
        .filter { it == ScheduleType.EverySomeDayOfWeekOfMonth }
        .flatMapLatest { _repeatPeriod }
        .map { it ?: 0 }
        .map { period -> period.extractDayOfWeek() }
    val weekOfMonth = _scheduleType
        .map { ScheduleType.valueOf(it) }
        .filter { it == ScheduleType.EverySomeDayOfWeekOfMonth }
        .flatMapLatest { _repeatPeriod }
        .map { it ?: 0 }
        .map { period -> period.extractWeekOfMonth() }

    val businessDaysOnly = _businessDaysOnly
    val executeAutomatically = _executeAutomatically
    val generateNumber = _generateNumber

    fun isScheduleCorrect(): Boolean {
        val type = ScheduleType.valueOf(_scheduleType.value)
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
        savedStateHandle["schedule-type"] = value.name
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

    override suspend fun save(): Boolean {
        val sourceId = if (!_duplicate.value)
            (_id.value.toId() as? Id.ScheduledTransactionId)?.value ?: emptyGuid()
        else
            emptyGuid()

        database.runInTransaction {
            if (_autoCorrectAmount) {
                checkAutoCorrectAmount()
            }

            val transactionId = saveScheduledTransaction(sourceId)
            saveScheduledSplits(transactionId)

            val scheduledTransaction =
                database.scheduledTransactionDao.get(transactionId) ?: return@runInTransaction
            val otherScheduledTransaction = database.scheduledTransactionDao.getOther(transactionId)
            val scheduledSplits = database.scheduledTransactionDao.getSplits(transactionId)

            //Updating history
            val historyEditMode = if (sourceId.isEmpty())
                ScheduleEditHistory.Create
            else
                ScheduleEditHistory.Edit
            scheduledTransaction.updateHistory(
                database,
                otherScheduledTransaction,
                scheduledSplits,
                getTags(),
                historyEditMode,
                increaseTime = false
            )
        }

        val changed = this.hasChanges.value
        discardChanges()
        return changed
    }

    private fun updateNextPayDate() {
        val dt = LocalDateTime.parse(_date.value)
        savedStateHandle["schedule-next-pay-date"] =
            ScheduleType.valueOf(_scheduleType.value).getNextPayDate(
                dt,
                dt,
                _payedCount.value,
                _repeatPeriod.value,
                _businessDaysOnly.value
            ).toString()
    }

    private suspend fun saveScheduledTransaction(id: Uuid): Uuid {
        val scheduledTransaction = if (id.isNotEmpty())
            database.scheduledTransactionDao.get(id) ?: return id
        else
            ScheduledTransaction()

        scheduledTransaction.type = ScheduleType.valueOf(_scheduleType.value)
        scheduledTransaction.repeatPeriod = _repeatPeriod.value
        scheduledTransaction.repeatCount = _repeatCount.value
        scheduledTransaction.nextPayDate =
            savedStateHandle.get<String>("schedule-next-pay-date")?.let {
                LocalDateTime.parse(it)
            } ?: date.value.value
        scheduledTransaction.payedCount = _payedCount.value
        scheduledTransaction.isBusinessDaysOnly = _businessDaysOnly.value
        scheduledTransaction.isExecuteAutomatically = _executeAutomatically.value
        scheduledTransaction.isGenerateNumber = _generateNumber.value

        scheduledTransaction.receiverId = this@ScheduledTransactionEditViewModel.receiverId
        scheduledTransaction.date = date.value.value
        scheduledTransaction.accountId = this@ScheduledTransactionEditViewModel.accountId
        scheduledTransaction.amount = amount
        scheduledTransaction.categoryId = this@ScheduledTransactionEditViewModel.categoryId
        scheduledTransaction.projectId = this@ScheduledTransactionEditViewModel.projectId
        scheduledTransaction.isConfirmed = _confirmed.value
        scheduledTransaction.number = numberText.value.trim { it <= ' ' }.ifBlank { null }
        scheduledTransaction.memo = memoText.value.trim { it <= ' ' }.ifBlank { null }
        scheduledTransaction.contact = contactText.value.trim { it <= ' ' }.ifBlank { null }
        if (otherAccountId == null) {
            scheduledTransaction.otherTransactionId = null
        }
        if (scheduledTransaction.id.isNotEmpty()) {
            val oldTransaction = database.scheduledTransactionDao.get(id)
            if (oldTransaction!!.otherTransactionId != null) {
                //Edited transfer - need to update other account balance
                if (scheduledTransaction.otherTransactionId == null) {
                    //removing transaction when changing transfer to transaction
                    val oldOtherTransaction =
                        database.scheduledTransactionDao.get(oldTransaction.otherTransactionId!!)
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

        //Saving transaction
        if (scheduledTransaction.id.isNotEmpty()) {
            database.scheduledTransactionDao.update(scheduledTransaction)
        } else {
            database.scheduledTransactionDao.add(scheduledTransaction.apply {
                this.id = Uuid.new()
            })
        }

        processScheduledTransactionTags(scheduledTransaction.id)

        var otherScheduledTransaction: ScheduledTransaction? = null
        if (otherAccountId != null) {
            otherScheduledTransaction =
                if (id.isNotEmpty())
                    database.scheduledTransactionDao.getOther(id) ?: ScheduledTransaction()
                else
                    ScheduledTransaction()
            // Recurring parameters for paired schedule
            otherScheduledTransaction.type = ScheduleType.None
            otherScheduledTransaction.repeatPeriod = scheduledTransaction.repeatPeriod
            otherScheduledTransaction.repeatCount = scheduledTransaction.repeatCount
            otherScheduledTransaction.nextPayDate = scheduledTransaction.nextPayDate
            otherScheduledTransaction.payedCount = scheduledTransaction.payedCount
            otherScheduledTransaction.isBusinessDaysOnly = scheduledTransaction.isBusinessDaysOnly
            otherScheduledTransaction.isExecuteAutomatically =
                scheduledTransaction.isExecuteAutomatically
            otherScheduledTransaction.isGenerateNumber = scheduledTransaction.isGenerateNumber
            // Transaction parameters for paired schedule
            otherScheduledTransaction.receiverId = this@ScheduledTransactionEditViewModel.receiverId
            otherScheduledTransaction.date = date.value.value
            otherScheduledTransaction.accountId = otherAccountId!!
            if (isCurrencyTransfer) {
                val otherAmount = (_otherAmount.value?.convertToBigDecimal() ?: amount).abs()
                    .multiply(BigDecimal.fromInt(amount.negate().signum()))
                otherScheduledTransaction.amount = otherAmount
            } else {
                otherScheduledTransaction.amount = amount.negate()
            }
            otherScheduledTransaction.categoryId = null
            otherScheduledTransaction.projectId = this@ScheduledTransactionEditViewModel.projectId
            otherScheduledTransaction.isConfirmed = _confirmed.value
            otherScheduledTransaction.memo = memoText.value.trim { it <= ' ' }.ifBlank { null }
            otherScheduledTransaction.contact =
                contactText.value.trim { it <= ' ' }.ifBlank { null }
            // Saving other transaction
            if (otherScheduledTransaction.id.isNotEmpty()) {
                database.scheduledTransactionDao.update(otherScheduledTransaction)
            } else {
                // Created new other transaction, making link
                otherScheduledTransaction.otherTransactionId = scheduledTransaction.id
                database.scheduledTransactionDao.add(otherScheduledTransaction.apply {
                    this.id = Uuid.new()
                })
                scheduledTransaction.otherTransactionId = otherScheduledTransaction.id
                database.scheduledTransactionDao.update(scheduledTransaction)
            }
            processScheduledTransactionTags(otherScheduledTransaction.id)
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

    private suspend fun processScheduledTransactionTags(transactionId: Uuid) {
        val tagsToSave: Set<String> = HashSet(getTags())
        val currentTags = database.tagDao.getScheduledTags(transactionId)
        //Removing tags
        for (tag in currentTags) {
            if (!tagsToSave.contains(tag)) {
                database.tagDao.removeScheduledTag(transactionId, tag)
            }
        }
        //Adding new tags
        val allTags = database.tagDao.allTagsFlow.first()
        for (tag in tagsToSave) {
            if (!currentTags.contains(tag)) {
                if (!allTags.contains(tag)) database.tagDao.addTag(Tag(id = Uuid.new(), name = tag))
                database.tagDao.addScheduledTransactionTag(Uuid.new(), transactionId, tag)
            }
        }
    }

    private suspend fun saveScheduledSplits(transactionId: Uuid) {
        val dao = database.scheduledTransactionDao
        for (split in _splits.value) {
            val entity = when (split.state) {
                SplitState.Add -> {
                    ScheduledSplit(
                        id = Uuid.new(),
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

    private suspend fun fillFieldsFromScheduledTransaction(
        transaction: ScheduledTransaction?,
        duplicate: Boolean
    ) {
        if (accountId.isEmpty()) {
            savedStateHandle["account"] = (
                    transaction?.accountId
                        ?: appPreferenceAccessor.lastUsedAccountIdFlow.first().ifNullOrEmpty {
                            database.accountDao.firstOpenId() ?: database.accountDao.firstId()
                        } ?: emptyGuid()
                    ).asString()
        }
        savedStateHandle["amount"] = (transaction?.amount ?: BigDecimal.zero()).convertToString()
        savedStateHandle["category"] = transaction?.categoryId?.asString()
        if (transaction?.otherTransactionId != null) {
            database.scheduledTransactionDao.getOther(transaction.id)?.let { other ->
                savedStateHandle["other-account"] = other.accountId.asString()
                savedStateHandle["other-amount"] = other.amount.convertToString()
            }
        }
        savedStateHandle["receiver"] = transaction?.receiverId?.asString()
        savedStateHandle["project"] = transaction?.projectId?.asString()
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
            _splits.update {
                splits.map {
                    splitDataModelFactory.from(
                        it,
                        currency,
                        transactionPreferenceAccessor.preserveDecimalsFlow.first(),
                        if (duplicate) SplitState.Add else SplitState.NoChanges
                    )
                }
            }
            if (splits.isNotEmpty()) {
                savedStateHandle["project"] = null
                savedStateHandle["category"] = null
            }
            savedStateHandle["tags"] = database.tagDao.getScheduledTags(transaction.id).encodeTags()
        } else {
            savedStateHandle["tags"] = ""
        }
    }

    private fun fillScheduleFields(transaction: ScheduledTransaction?, duplicate: Boolean) {
        savedStateHandle["schedule-type"] =
            if (!duplicate) (transaction?.type
                ?: ScheduleType.Once).name else ScheduleType.Once.name
        savedStateHandle["schedule-repeat-period"] = transaction?.repeatPeriod
        savedStateHandle["schedule-repeat-count"] = transaction?.repeatCount
        savedStateHandle["schedule-payed-count"] =
            if (!duplicate) (transaction?.payedCount ?: 0) else 0
        savedStateHandle["schedule-business-days-only"] = transaction?.isBusinessDaysOnly ?: false
        savedStateHandle["schedule-execute-automatically"] =
            transaction?.isExecuteAutomatically ?: false
        savedStateHandle["schedule-generate-number"] = transaction?.isGenerateNumber ?: false
        savedStateHandle["schedule-next-pay-date"] = (
                if (!duplicate)
                    (transaction?.nextPayDate ?: currentLocalDateTime())
                else
                    currentLocalDateTime()
                ).toString()
    }

    init {
        viewModelScope.launch {
            combine(
                _id_typed.filter { it is Id.ScheduledTransactionId },
                _duplicate
            ) { id, duplicate ->
                Pair((id as Id.ScheduledTransactionId).value, duplicate)
            }.collect { (id, duplicate) ->
                val transaction = if (id.isNotEmpty())
                    database.scheduledTransactionDao.get(id)
                else
                    null

                savedStateHandle["date"] = (if (!duplicate)
                    transaction?.date ?: currentLocalDateTime()
                else
                    currentLocalDateTime()).toString()

//                discardChanges()
                fillFieldsFromScheduledTransaction(transaction, duplicate)
                // Schedule parameters
                fillScheduleFields(transaction, duplicate)
            }
        }

        viewModelScope.launch {
            _id_typed
                .filterIsInstance<Id.ScheduleRegularTransaction>()
                .map { it.value }
                .filter { it.isNotEmpty() }
                .collect { id ->
                    val transaction = database.transactionDao.get(id)

                    savedStateHandle["date"] = currentLocalDateTime().toString()

//                    discardChanges()
                    fillFieldsFromTransaction(transaction, true)
                    savedStateHandle["use-location"] = false
                    savedStateHandle["number"] = ""
                    // Schedule parameters
                    fillScheduleFields(null, false)
                }
        }

        viewModelScope.launch {
            combine(
                _scheduleType.map { ScheduleType.valueOf(it) },
                _date.map { LocalDateTime.parse(it) },
                _payedCount,
                _repeatPeriod,
                _businessDaysOnly
            ) { type, date, count, period, businessDays ->
                savedStateHandle["schedule-next-pay-date"] =
                    type.getNextPayDate(
                        date,
                        date,
                        count,
                        period,
                        businessDays
                    ).toString()
            }.collect {}
        }

        viewModelScope.launch {
            _date.collect {
                updateNextPayDate()
            }
        }
    }
}
