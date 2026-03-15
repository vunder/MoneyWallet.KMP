package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.toBigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.ProjectUiModel
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.convertToString
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.roundBy
import ru.alexeystarchikov.moneywallet.extensions.sumBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.AutoFillingFieldsHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getSafeDateFormat
import ru.alexeystarchikov.moneywallet.helpers.getSafeTimeFormat
import ru.alexeystarchikov.moneywallet.helpers.ifEmpty
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.removeLineBreaks
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.toImmutableList
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.CategoryData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.Id
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ProjectData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitSumAmount
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitUiModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.convert
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.isNotEmpty
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.toId
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class, FormatStringsInDatetimeFormats::class)
abstract class TransactionEditViewModelBase(
    protected val savedStateHandle: SavedStateHandle,
    protected val database: IMoneyWalletDatabase,
    protected val transactionPreferenceAccessor: TransactionPreferenceAccessor,
    protected val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val categoryUiModelFactory: CategoryUiModelFactory,
    protected val splitDataModelFactory: SplitDataModelFactory,
    private val contactsReader: SystemContactsProvider,
    private val platform: Platform
) : ViewModel() {
    protected val _id = savedStateHandle.getStateFlow("id", Id.Empty.convert())
    protected val _id_typed = _id.map { it.toId() }
    protected val _duplicate = savedStateHandle.getStateFlow("duplicate", false)

    val editMode = combine(_id_typed, _duplicate) { id, duplicate ->
        id.isNotEmpty() && id !is Id.ScheduleRegularTransaction && !duplicate
    }
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    private val _hasChanges = savedStateHandle.getStateFlow("changed", false)
    protected val _date = savedStateHandle.getStateFlow("date", currentLocalDateTime().toString())
    private val _dateFormat = platform.shortDateFormat.getSafeDateFormat()
    private val _timeFormat = platform.shortTimeFormat.getSafeTimeFormat()
    protected val _amount =
        savedStateHandle.getStateFlow<String?>("amount", null)
            .map {
                if (it.isNullOrBlank())
                    BigDecimal.zero().convertToString()
                else
                    it
            }
    protected val _otherAmount =
        savedStateHandle.getStateFlow<String?>("other-amount", BigDecimal.ZERO.convertToString())
    protected var _autoCorrectAmount = false
    private val _accountId = savedStateHandle.getStateFlow<String?>("account", null)
    private val _accountChanged = savedStateHandle.getStateFlow("account-changed", false)

    private val _accountFlow = combine(
        _accountId
            .map { it?.toUUID() }
//            .flatMapLatest {
//                if (it != null)
//                    flowOf(it)
//                else
//                    appPreferenceAccessor.lastUsedAccountIdFlow
//            }
            .filterNotNull(),
        editMode,
        database.accountRepo.allWithBalance
    ) { id, editMode, allAccounts ->
        val account = allAccounts.firstOrNull { it.id == id }
        if (account == null) {
            if (editMode)
                changed()
            return@combine Account.UNKNOWN
//            if (id.isNotEmpty()) {
//                if (editMode)
//                    changed()
//                return@combine Account.UNKNOWN
//            } else {
//                return@combine allAccounts.firstOrNull() ?: Account.UNKNOWN
//            }
        }
        return@combine account
    }
        .flatMapLatest { account ->
            database.currencyDao.byId(account.currencyId)
                .flatMapLatest { currency ->
                    transactionPreferenceAccessor.preserveDecimalsFlow.map { preserveDecimals ->
                        currency?.setPreserveDecimals(preserveDecimals)
                        currency
                    }
                }
                .map { account to (it ?: Currency.UNKNOWN) }
        }
        .shareIn(viewModelScope, SharingStarted.Lazily, 1)
    protected val _categoryId = savedStateHandle.getStateFlow<String?>("category", null)
    private val _otherAccountId = savedStateHandle.getStateFlow<String?>("other-account", null)
    protected val _receiverId = savedStateHandle.getStateFlow<String?>("receiver", null)
    protected val _projectId = savedStateHandle.getStateFlow<String?>("project", null)
    protected val _confirmed = savedStateHandle.getStateFlow("confirmed", false)
    private val _memo = savedStateHandle.getStateFlow("memo", "")
    private val _number = savedStateHandle.getStateFlow("number", "")
    private val _autoGenerateNumber = savedStateHandle.getStateFlow(
        "auto-generate-number",
        false
    )
    private val _canReadContacts = savedStateHandle.getStateFlow("can-read-contacts", false)
    private val _contact = savedStateHandle.getStateFlow("contact", "")

    protected val _splits = MutableStateFlow<List<SplitDataModel>>(emptyList())
    val splits = _splits
        .map { list ->
            list
                .filter { it.state != SplitState.Delete }
                .map { it.item }
                .toImmutableList()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), persistentListOf())

    private val _tags = savedStateHandle.getStateFlow("tags", emptyList<String>())
    val tags = _tags.map { it.toImmutableList() }
    val allTags = database.tagDao.allTagsFlow.map { it.toImmutableList() }
    protected fun getTags() = savedStateHandle.get<List<String>>("tags") ?: emptyList()

    val hasChanges = _hasChanges

    val date = _date.map { LocalDateTime.parse(it) }
        .map {
            TransactionDate(
                year = null,
                dateText = _dateFormat.format(it.date),
                timeText = _timeFormat.format(it.time),
                value = it
            )
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, TransactionDate.Unknown)
    val account = combine(_accountFlow, transactionPreferenceAccessor.preserveDecimalsFlow)
    { (account, currency), preserveDecimals ->
        AccountUiModel.GenericAccountUiModel(
            id = account.id,
            name = account.name,
            type = account.type,
            balance = AccountBalance(
                account.balance!!,
                account.balance.formatWith(platform, currency, preserveDecimals)
            )
        )
    }
        .stateIn(viewModelScope, SharingStarted.Lazily, AccountUiModel.EMPTY)
    val sourceAccount = _accountFlow

    var currencyDigits: Int = 2
        protected set

    val amountText =
        combine(
            _accountFlow,
            _amount.map { it.convertToBigDecimal() },
            transactionPreferenceAccessor.preserveDecimalsFlow
        ) { (_, currency), amount, preserveDecimals ->
            amount.formatWith(platform, currency, preserveDecimals)
        }.stateIn(viewModelScope, SharingStarted.Lazily, "?")

    val category = combine(
        _categoryId.map { it?.toUUID() },
        _otherAccountId.map { it?.toUUID() },
        splits,
        transactionPreferenceAccessor.preserveDecimalsFlow
    ) { categoryId, accountId, splits, preserveDecimals ->
        if (splits.isNotEmpty())
            CategoryData.Splits()
        else if (categoryId != null) {
            database.categoryDao.getFlow(categoryId).first()?.let { category ->
                CategoryData.Category(categoryUiModelFactory.from(category))
            }
        } else if (accountId != null) {
            val otherAccount = database.accountRepo.allWithBalance.first()
                .first { it.id == accountId }
            val currency = database.currencyRepo.observeAll.first()
                .first { it.id == otherAccount.currencyId }
            currency.setPreserveDecimals(transactionPreferenceAccessor.preserveDecimalsFlow.first())
            CategoryData.Transfer(
                AccountUiModel.GenericAccountUiModel(
                    id = otherAccount.id,
                    name = otherAccount.name,
                    type = otherAccount.type,
                    balance = AccountBalance(
                        otherAccount.balance!!,
                        otherAccount.balance.formatWith(platform, currency, preserveDecimals)
                    )
                )
            )
        } else {
            null
        }
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), null)

    var isNegative = true
        private set

    val receiverName = _receiverId
        .map { it?.toUUID() }
        .map {
            if (it != null)
                database.receiverDao.get(it)?.name
            else
                null
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), null)
    val project = combine(_projectId.map { it?.toUUID() }, splits) { projectId, splits ->
        if (splits.isNotEmpty())
            ProjectData.Splits()
        else if (projectId != null) database.projectDao.get(projectId)?.let { project ->
            ProjectData.Project(project.fullName ?: project.name)
        } else
            null
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), null)
    val confirmed = _confirmed

    val memoText = _memo
    val numberText = _number
    val contactText = _contact
    val systemContacts = _canReadContacts
        .filter { it }
        .map { contactsReader.getContacts().toImmutableList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), persistentListOf())

    abstract fun setId(value: Uuid)

    protected fun changed() = savedStateHandle.set("changed", true)
    fun discardChanges() = savedStateHandle.set("changed", false)

    fun setDate(value: LocalDate) {
        savedStateHandle["date"] = value.atTime(LocalDateTime.parse(_date.value).time).toString()
        changed()
    }

    fun setTime(value: LocalTime) {
        savedStateHandle["date"] = LocalDateTime.parse(_date.value).date.atTime(value).toString()
        changed()
    }

    var amount: BigDecimal
        get() = savedStateHandle.get<String>("amount")?.convertToBigDecimal() ?: BigDecimal.zero()
        set(value) {
            if (amount != value) {
                savedStateHandle["amount"] = value.convertToString()
                changed()
            }
        }

    protected suspend fun checkAutoCorrectAmount() {
        database.categoryDao.getFlow(categoryId).first()?.let { c ->
            amount =
                if (c.isIncome) {
                    amount.abs()
                } else {
                    amount.abs().negate()
                }
        }
    }

    val otherAmount: BigDecimal
        get() = savedStateHandle.get<String>("other-amount")?.convertToBigDecimal()
            ?: BigDecimal.zero()

    val accountId: Uuid
        get() = savedStateHandle.get<String>("account")?.toUUID() ?: emptyGuid()

    fun setAccountId(value: Uuid) = viewModelScope.launch(Dispatchers.IO) {
        if (accountId != value) {
            savedStateHandle["account"] = value.asString()
            savedStateHandle["account-changed"] = true
            if (_autoGenerateNumber.first() && !editMode.first())
                savedStateHandle["number"] = getNextNumber(value)
            else
                savedStateHandle["number"] = ""
            changed()
        }
    }

    val categoryId: Uuid?
        get() = savedStateHandle.get<String>("category")?.toUUID()

    fun setCategoryId(value: Uuid?) = viewModelScope.launch(Dispatchers.IO) {
        savedStateHandle["category"] = value?.asString()
        savedStateHandle["other-account"] = null
        savedStateHandle["other-amount"] = BigDecimal.zero().convertToString()
        if (_autoCorrectAmount) {
            checkAutoCorrectAmount()
        }
        clearSplits()
        changed()
    }

    val preferredCategoryId = combine(
        _categoryId.map { it?.toUUID() },
        _otherAccountId,
        appPreferenceAccessor.lastUsedCategoryIdFlow
    ) { category, otherAccount, lastUsedCategory ->
        if (category == null && otherAccount == null)
            lastUsedCategory?.ifEmpty { null }
        else
            category
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val preferredAccountId = combine(
        _categoryId.map { it?.toUUID() },
        _otherAccountId.map { it?.toUUID() },
        appPreferenceAccessor.lastUsedTransferAccountIdFlow
    ) { category, otherAccount, lastUsedTransferAccount ->
        if (category == null && otherAccount == null)
            lastUsedTransferAccount?.ifEmpty { null }
        else
            otherAccount
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    var otherAccountId: Uuid?
        get() = savedStateHandle.get<String>("other-account")?.toUUID()
        set(value) {
            savedStateHandle["other-account"] = value?.asString()
            savedStateHandle["category"] = null
//            savedStateHandle["other-amount"] = amount.convertToString()
            savedStateHandle["other-amount"] = null
            clearSplits()
            changed()
        }

    fun clearCategory() {
        savedStateHandle["category"] = null
        savedStateHandle["other-account"] = null
        clearSplits()
        changed()
    }

    val receiverId: Uuid?
        get() = savedStateHandle.get<String>("receiver")?.toUUID()

    fun setReceiverId(value: Uuid?) = viewModelScope.launch(Dispatchers.IO) {
        if (value != null
            && _receiverId.value == null
            && transactionPreferenceAccessor.transactionAutoFillFlow.first()
            && !editMode.first()
            && _id_typed.first() !is Id.ScheduledTransactionId
        ) {
            fillReceiverData(value)
        }
        savedStateHandle["receiver"] = value?.asString()
        changed()
    }

    private suspend fun fillReceiverData(receiverId: Uuid) {
        val transaction = database.transactionDao.getLatestTransactionForReceiver(receiverId)
        if (transaction != null) {
            val helper =
                AutoFillingFieldsHelper(transactionPreferenceAccessor.autoFillingFieldsFlow.first())
            //Account
            if (!_accountChanged.value && (helper.allFields() || helper.account())) {
                if (_accountId.value?.toUUID() != transaction.accountId) {
                    setNumber("")
                }
                database.accountDao.all().firstOrNull { it.id == transaction.accountId }?.let {
                    setAccountId(it.id).join()
                }
            }
            //Amount
            if (amount.compareTo(BigDecimal.ZERO) == 0 && (helper.allFields() || helper.amount())) {
                amount = transaction.amount
            }
            val interrupt =
                _categoryId.value != null || _otherAccountId.value != null || _projectId.value != null || _contact.value.isNotBlank() || _memo.value.isNotBlank()
            if (!interrupt) {
                if (!hasSplits) {
                    //Category
                    if (helper.allFields() || helper.category()) {
                        if (transaction.categoryId != null && _categoryId.value == null) {
                            setCategoryId(transaction.categoryId).join()
                        } else if (transaction.otherTransactionId != null && _otherAccountId.value == null) {
                            val otherTransaction =
                                database.transactionDao.get(transaction.otherTransactionId!!)
                            otherAccountId = otherTransaction?.accountId
                        }
                    }
                    //Project
                    if (_projectId.value == null && transaction.projectId != null && (helper.allFields() || helper.project())) {
                        this.projectId = transaction.projectId
                    }
                    //Splits
                    if (helper.allFields() || helper.splits()) {
                        val splits = database.transactionDao.getSplits(transaction.id)
                        val currency = database.currencyDao.getForAccount(transaction.accountId)
                            ?: Currency.UNKNOWN
                        currency.setPreserveDecimals(transactionPreferenceAccessor.preserveDecimalsFlow.first())
                        if (splits.isNotEmpty()) {
                            clearSplits()
                            _splits.update {
                                splits.map {
                                    splitDataModelFactory.from(
                                        it,
                                        currency,
                                        transactionPreferenceAccessor.preserveDecimalsFlow.first(),
                                        SplitState.Add
                                    )
                                }
                            }
                        }
                    }
                }
                //Memo
                if (transaction.memo != null && !transaction.memo.isNullOrBlank() && (helper.allFields() || helper.memo())) {
                    setMemo(transaction.memo.removeLineBreaks() ?: "")
                }
                //Contact
                if (transaction.contact != null && !transaction.contact.isNullOrBlank() && (helper.allFields() || helper.contact())) {
                    setContact(transaction.contact ?: "")
                }
                readTransactionData(transaction.id)
            }
        }
    }

    protected open suspend fun readTransactionData(id: Uuid) {}

    var projectId: Uuid?
        get() = savedStateHandle.get<String>("project")?.toUUID()
        set(value) {
            savedStateHandle["project"] = value?.asString()
            clearSplits()
            changed()
        }

    val preferredProjectId = combine(
        _projectId.map { it?.toUUID() },
        appPreferenceAccessor.lastUsedProjectIdFlow
    ) { project, lastUsedProject ->
        project ?: lastUsedProject?.ifEmpty { null }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setConfirmed(value: Boolean) {
        savedStateHandle["confirmed"] = value
        changed()
    }

    fun setMemo(value: String) {
        savedStateHandle["memo"] = value
        changed()
    }

    fun setCanReadContacts(value: Boolean) = savedStateHandle.set("can-read-contacts", value)

    fun setContact(value: String) {
        savedStateHandle["contact"] = value
        changed()
    }

    fun setNumber(value: String) {
        savedStateHandle["number"] = value
        savedStateHandle["auto-generate-number"] = false
        changed()
    }

    fun generateNumber() = viewModelScope.launch {
        setNumber(getNextNumber(accountId))
    }

    protected suspend fun getNextNumber(accountId: Uuid): String {
        val numberText = database.transactionDao.getLatestNumber(accountId)
        if (!numberText.isNullOrBlank()) {
            try {
                val number = numberText.toLong() + 1
                return number.toString()
            } catch (e: NumberFormatException) {
                CrashesHelper.logError(
                    e,
                    "TransactionEditViewModelBase.getNextNumber.numberText",
                    mutableMapOf("numberText" to numberText)
                )
            }
            return numberText
        }
        return "1"
    }

    val useContacts = transactionPreferenceAccessor.useContactsFlow

    /**
     * Splits
     */
    val splitsSum = combine(
        _accountFlow,
        _amount.map { it.convertToBigDecimal() },
        splits,
        transactionPreferenceAccessor.preserveDecimalsFlow
    ) { (account, currency), amount, splits, preserveDecimals ->
        val sum = splits.sumBigDecimal { it.amount.value }

        //Calculating extra
        val extra = amount.subtract(sum)
        val hasExtra = extra != BigDecimal.ZERO && extra.abs() > BigDecimal.fromDouble(1e-6)

        val exceeded = (amount > BigDecimal.ZERO && hasExtra && extra < BigDecimal.ZERO
                || amount < BigDecimal.ZERO && hasExtra && extra > BigDecimal.ZERO)

        val sumText = sum.formatWith(platform, currency, preserveDecimals)
        val extraText = extra.abs().formatWith(platform, currency, preserveDecimals)
        when {
            splits.isEmpty() || !hasExtra -> SplitSumAmount.Normal(sumText)

            exceeded -> SplitSumAmount.Exceed(sumText, extraText, extra)

            else -> SplitSumAmount.NotAssigned(sumText, extraText, extra)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), SplitSumAmount.Normal(""))

    fun editSplit(
        splitId: Uuid?,
        categoryId: Uuid?,
        projectId: Uuid?,
        amount: BigDecimal,
        memo: String
    ) = viewModelScope.launch(Dispatchers.IO) {
        savedStateHandle["project"] = null
        savedStateHandle["category"] = null
        val category = categoryId?.let { database.categoryDao.getFlow(it).first() }
        val project = projectId?.let { database.projectDao.get(it) }
        val currency = _accountFlow.first().second
        val preserveDecimals = transactionPreferenceAccessor.preserveDecimalsFlow.first()
        _splits.update { value ->
            val existing = value.firstOrNull { it.item.id == splitId }
            if (existing != null) {
                value.map {
                    if (it == existing)
                        it.copy(
                            state = if (it.state != SplitState.Add) SplitState.Edit else SplitState.Add,
                            item = it.item.copy(
                                category = categoryUiModelFactory.from(category),
                                project = project?.let { p ->
                                    ProjectUiModel(p.id, p.fullName ?: p.name)
                                },
                                amount = if (amount > BigDecimal.ZERO
                                    || amount.abs().toDouble() < 1e-6
                                )
                                    Amount.IncomeAmount(
                                        amount.formatWith(
                                            platform,
                                            currency,
                                            preserveDecimals
                                        ), amount
                                    )
                                else
                                    Amount.ExpenseAmount(
                                        amount.formatWith(
                                            platform,
                                            currency,
                                            preserveDecimals
                                        ), amount
                                    ),
                                memo = memo
                            )
                        )
                    else
                        it
                }
            } else {
                value + listOf(
                    SplitDataModel(
                        SplitState.Add,
                        SplitUiModel(
                            splitId ?: Uuid.new(),
                            categoryUiModelFactory.from(category),
                            project?.let { ProjectUiModel(it.id, it.fullName ?: it.name) },
                            if (amount > BigDecimal.ZERO || amount.abs().toDouble() < 1e-6)
                                Amount.IncomeAmount(
                                    amount.formatWith(
                                        platform,
                                        currency,
                                        preserveDecimals
                                    ), amount
                                )
                            else
                                Amount.ExpenseAmount(
                                    amount.formatWith(
                                        platform,
                                        currency,
                                        preserveDecimals
                                    ), amount
                                ),
                            memo
                        )
                    )
                )
            }
        }
        changed()
    }

    fun deleteSplit(item: SplitUiModel) {
        _splits.update { list ->
            val listItem = list.find { it.item.id == item.id }
            if (listItem != null) {
                if (listItem.state == SplitState.Add) {
                    changed()
                    list - setOf(listItem)
                } else {
                    list.map {
                        if (it.item.id == item.id) {
                            changed()
                            it.copy(state = SplitState.Delete, item = item)
                        } else {
                            it
                        }
                    }
                }
            } else {
                list
            }
        }
    }

    val hasSplits get() = _splits.value.any { it.state != SplitState.Delete }

    protected fun clearSplits() {
        _splits.update { list ->
            if (list.isNotEmpty() && list.any { it.state != SplitState.Delete })
                changed()
            list
                .filter { it.state == SplitState.Edit || it.state == SplitState.NoChanges }
                .map { it.copy(state = SplitState.Delete) }
        }
    }

    val fieldsOrder = transactionPreferenceAccessor.fieldsOrderFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), emptyList())

    val splitsHasRemain =
        combine(splits, _amount.map { it.convertToBigDecimal() }) { splits, amount ->
            val sum = splits.sumBigDecimal { it.amount.value }
            //Calculating extra
            val extra = amount.subtract(sum)
            return@combine splits.size > 1 && extra.abs() > BigDecimal.fromDouble(1e-6)
        }.stateIn(viewModelScope, SharingStarted.Lazily, false)

    /**
     * If split sum does not equal to transaction amount and number of split is 2 or more,
     * then this will split the rest over all splits
     */
    fun shareSplit() = viewModelScope.launch(Dispatchers.IO) {
        val currency = _accountFlow.first().second
        val splits = splits.value
        val sum = splits.sumBigDecimal { i -> i.amount.value }
        val extra = amount.subtract(sum)
        val portion =
            extra.divide(splits.size.toBigDecimal(decimalMode = BigDecimalTypeConverter.DECIMAL_MODE))
                .roundBy(currency.digits)

        var splitSum = BigDecimal.ZERO
        for (i in 0..<(splits.size - 1)) {
            val s = splits[i]
            editSplit(
                splitId = s.id,
                categoryId = if (s.category is CategoryUiModel.Empty) null else s.category.id,
                projectId = s.project?.id,
                amount = s.amount.value + portion,
                memo = s.memo
            )
            splitSum += s.amount.value + portion
        }
        val s = splits.last()
        editSplit(
            splitId = s.id,
            categoryId = if (s.category is CategoryUiModel.Empty) null else s.category.id,
            projectId = s.project?.id,
            amount = amount - splitSum,
            memo = s.memo
        )
    }

    /**
     * Change transaction amount to split sum if split sum does not equal transaction amount
     */
    fun changeAmountToSplitSum() {
        val sum = splits.value.sumBigDecimal { it.amount.value }
        val extra = amount.subtract(sum)
        if (extra.compareTo(BigDecimal.ZERO) == 0)
            return

        this.amount = sum
    }

    /**
     * Creates new splits with the amount that equals to difference between split sum and transaction amount
     */
    fun newSplitWithExtra() {
        val sum = splits.value.sumBigDecimal { it.amount.value }
        val extra = amount.subtract(sum)
        if (extra.compareTo(BigDecimal.ZERO) == 0)
            return

        editSplit(
            splitId = Uuid.new(),
            categoryId = null,
            projectId = null,
            amount = extra,
            memo = ""
        )
    }

    /**
     * Save transaction
     */
    var isCurrencyTransfer: Boolean = false
        protected set

    fun addTag(value: String) {
        savedStateHandle["tags"] = _tags.value + listOf(value)
        changed()
    }

    fun removeTag(value: String) {
        savedStateHandle["tags"] = _tags.value - setOf(value)
        changed()
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            savedStateHandle["auto-generate-number"] =
                transactionPreferenceAccessor.generateTransactionNumberFlow.first()
        }

        viewModelScope.launch(Dispatchers.IO) {
            combine(_accountFlow, _otherAccountId.map { it?.toUUID() }) { account, otherId ->
                if (otherId == null) {
                    false
                } else {
                    val otherCurrency = database.currencyDao.getForAccount(otherId)

                    otherCurrency?.id != account.second.id
                }
            }.collect { isCurrencyTransfer = it }
        }

        viewModelScope.launch(Dispatchers.IO) {
            combine(
                _categoryId.map { it?.toUUID() }.flatMapLatest { database.categoryDao.getFlow(it) },
                _amount.map {
                    it.convertToBigDecimal()
                }
            ) { category, amount ->
                if (amount.compareTo(BigDecimal.ZERO) == 0)
                    category == null || !category.isIncome
                else
                    amount < BigDecimal.ZERO
            }.collect { isNegative = it }
        }

        viewModelScope.launch(Dispatchers.IO) {
            transactionPreferenceAccessor.autoCorrectAmountFlow.collect {
                _autoCorrectAmount = it
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            _accountId.filterNotNull()
                .map { it.toUUID() }
                .filterNotNull()
                .map { database.currencyDao.getForAccount(it) }
                .filterNotNull()
                .collect {
                    currencyDigits = it.digits
                }
        }
    }
}
