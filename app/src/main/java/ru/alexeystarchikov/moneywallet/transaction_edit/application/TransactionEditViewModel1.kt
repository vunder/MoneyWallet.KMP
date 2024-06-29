package ru.alexeystarchikov.moneywallet.transaction_edit.application

import android.util.Log
import androidx.core.database.getStringOrNull
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.ProjectUiModel
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.AutoFillingFieldsHelper
import ru.alexeystarchikov.moneywallet.helpers.ReceiptInfo
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.ifEmpty
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.removeLineBreaks
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.LocationSourceEnum
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionImage
import ru.alexeystarchikov.moneywallet.models.TransactionLocation
import ru.alexeystarchikov.moneywallet.services.ReceiptInfoService
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import ru.alexeystarchikov.moneywallet.services.notifications.models.UpdateAllWidgetsNotification
import ru.alexeystarchikov.moneywallet.services.retry
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.CategoryData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.LocationData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ProjectData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModelFactory
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitSumAmount
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitUiModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionImageData
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
import java.util.UUID
import javax.inject.Inject
import kotlin.math.min

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionEditViewModel1 @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val database: MoneyWalletDatabase,
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val memoProcessor: MemoProcessor,
    private val locationObserver: LocationObserver,
    private val categoryUiModelFactory: CategoryUiModelFactory,
    private val splitDataModelFactory: SplitDataModelFactory,
    private val contactsReader: SystemContactsProvider
) : ViewModel() {
    private val eventsReceiver = EventsReceiver()
    private val _id = savedStateHandle.getStateFlow("id", emptyGuid())
    private val _hasChanges = savedStateHandle.getStateFlow("changed", false)
    private val _duplicate = savedStateHandle.getStateFlow("duplicate", false)
    private val _date = savedStateHandle.getStateFlow("date", LocalDateTime.now())
    private val _dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
    private val _timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    private val _amount = savedStateHandle.getStateFlow("amount", BigDecimal.ZERO)
    private val _otherAmount = savedStateHandle.getStateFlow("other-amount", BigDecimal.ZERO)
    private val _accountId = savedStateHandle.getStateFlow("account", emptyGuid())
    private val _accountChanged = savedStateHandle.getStateFlow("account-changed", false)
    private val _accountFlow = _accountId
        .map { id ->
            val allAccounts = database.accountRepo.allWithCurrencyAndBalance.first()
            if (id.isEmpty())
                allAccounts.firstOrNull { it.account.isOpen } ?: allAccounts.first()
            else
                allAccounts.firstOrNull { it.account.id == id } ?: allAccounts.first()
        }
        .onEach { it.currency.setPreserveDecimals(appPreferenceAccessor.preserveDecimals) }
    private val _categoryId = savedStateHandle.getStateFlow<UUID?>("category", null)
    private val _otherAccountId = savedStateHandle.getStateFlow<UUID?>("other-account", null)
    private val _receiverId = savedStateHandle.getStateFlow<UUID?>("receiver", null)
    private val _projectId = savedStateHandle.getStateFlow<UUID?>("project", null)
    private val _confirmed = savedStateHandle.getStateFlow("confirmed", false)
    private val _useLocation = savedStateHandle.getStateFlow("use-location", false)
    private val _canTrackLocation = savedStateHandle.getStateFlow("can-track-location", false)
    private val _locationData =
        savedStateHandle.getStateFlow<LocationData>("location-data", LocationData.NoLocation)
    private val _memo = savedStateHandle.getStateFlow("memo", "")
    private val _number = savedStateHandle.getStateFlow("number", "")
    private val _canReadContacts = savedStateHandle.getStateFlow("can-read-contacts", false)
    private val _contact = savedStateHandle.getStateFlow("contact", "")
    private val _tags = savedStateHandle.getStateFlow("tags", emptyList<String>())
    private val _images = savedStateHandle.getStateFlow("images", emptyList<TransactionImageData>())

    private val _splits = MutableStateFlow<List<SplitDataModel>>(emptyList())
    val splits = _splits
        .map { list ->
            list
                .filter { it.state != SplitState.Delete }
                .map { it.item }
                .toImmutableList()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), persistentListOf())

    val editMode = combine(_id, _duplicate) { id, duplicate -> id.isNotEmpty() && !duplicate }
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    val date = _date
        .map {
            TransactionDate(
                year = null,
                dayMonth = it.toLocalDate(),
                dateText = _dateFormat.format(it),
                timeText = _timeFormat.format(it),
                value = Date.from(it.atZone(ZoneId.systemDefault()).toInstant())
            )
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, TransactionDate.Unknown)
    val account = _accountFlow
        .map {
            AccountUiModel.GenericAccountUiModel(
                id = it.account.id,
                name = it.account.name,
                type = it.account.type,
                balance = AccountBalance(
                    it.account.balance!!,
                    it.currency.amountToText(it.account.balance)
                )
            )
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, AccountUiModel.EMPTY)
    val sourceAccount = _accountFlow
    fun getCurrencyId() = database.accountDao[_accountId.value]?.currencyId
    val amountText = combine(_accountFlow, _amount) { account, amount ->
        account.currency.amountToText(amount)
    }.stateIn(viewModelScope, SharingStarted.Lazily, "?")
    val category = combine(_categoryId, _otherAccountId, splits) { categoryId, accountId, splits ->
        if (splits.isNotEmpty())
            CategoryData.Splits()
        else if (categoryId != null) {
            database.categoryDao[categoryId]?.let { category ->
                CategoryData.Category(categoryUiModelFactory.from(category))
            }
        } else if (accountId != null) {
            val otherAccount = database.accountRepo.allWithCurrencyAndBalance.first()
                .first { it.account.id == accountId }
            CategoryData.Transfer(
                AccountUiModel.GenericAccountUiModel(
                    id = otherAccount.account.id,
                    name = otherAccount.account.name,
                    type = otherAccount.account.type,
                    balance = AccountBalance(
                        otherAccount.account.balance!!,
                        otherAccount.currency.amountToText(otherAccount.account.balance)
                    )
                )
            )
        } else {
            null
        }
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), null)
    val isNegative = combine(
        _categoryId.map { database.categoryDao[it] },
        _amount
    ) { category, amount -> category?.isIncome == false || amount < BigDecimal.ZERO }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)

    val receiverName = _receiverId
        .map {
            if (it != null)
                database.receiverDao[it]?.name
            else
                null
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), null)
    val project = combine(_projectId, splits) { projectId, splits ->
        if (splits.isNotEmpty())
            ProjectData.Splits()
        else if (projectId != null) database.projectDao[projectId]?.let { project ->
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
    val tags = _tags.map { it.toImmutableList() }
    val allTags = database.tagDao.allTagsFlow.map { it.toImmutableList() }
    val hasChanges = _hasChanges
    val images = _images
        .map { list -> list.filter { it !is TransactionImageData.Remove } }
        .map { it.toImmutableList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), persistentListOf())

    /**
     * Location
     */
    val useLocationByDefault get() = transactionPreferenceAccessor.useLocationByDefault
    val useLocation = _useLocation
    val canChangeUseLocation =
        combine(editMode, _canTrackLocation) { edit, track -> !edit && track }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)

    /**
     * Wherever can changes location value to a manual from map:
     *   - new transaction with ability to add location data (location permission is explicitly assumed)
     *   - edit transaction with location permission and having some location value
     */
    val canChangeLocation = combine(
        editMode,
        _useLocation,
        _canTrackLocation,
        _locationData
    ) { editMode, useLocation, canTrack, data ->
        (!editMode && useLocation && canTrack)
                || (editMode && canTrack && (data is LocationData.ManualValue || data is LocationData.Value))
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)

    fun getLocationData() = _locationData.value
    val canSetLocation = combine(
        editMode,
        _canTrackLocation,
        _locationData.map { it is LocationData.NoLocation }.distinctUntilChanged()
    ) { editMode, canTrack, hasNoLocation -> editMode && hasNoLocation && canTrack }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)
    val canRemoveLocation = combine(
        editMode,
        _locationData.map { it is LocationData.Value || it is LocationData.ManualValue }
            .distinctUntilChanged()
    ) { editMode, hasLocation -> editMode && hasLocation }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)

    fun removeLocation() {
        savedStateHandle["location-data"] = LocationData.Removed
        changed()
    }

    fun setId(value: UUID) {
        setDuplicate(false)
        savedStateHandle["id"] = value
    }

    fun setDuplicate(value: Boolean) = savedStateHandle.set("duplicate", value)

    private fun changed() = savedStateHandle.set("changed", true)
    fun discardChanges() = savedStateHandle.set("changed", false)

    fun setDate(value: LocalDate) {
        savedStateHandle["date"] = value.atTime(_date.value.toLocalTime())
        changed()
    }

    fun setTime(value: LocalTime) {
        val date = _date.value
        savedStateHandle["date"] =
            date.toLocalDate().atTime(value.withSecond(date.second).withNano(date.nano))
        changed()
    }

    var amount: BigDecimal
        get() = savedStateHandle.get<BigDecimal>("amount") ?: BigDecimal.ZERO
        set(value) {
            savedStateHandle["amount"] = value
            changed()
        }

    val otherAmount: BigDecimal
        get() = savedStateHandle.get<BigDecimal>("other-amount") ?: BigDecimal.ZERO

    var accountId: UUID
        get() = savedStateHandle.get<UUID>("account") ?: emptyGuid()
        set(value) {
            savedStateHandle["account"] = value
            savedStateHandle["account-changed"] = true
            changed()
        }

    fun setDefaultAccountId(value: UUID) = savedStateHandle.set("account", value)

    var categoryId: UUID?
        get() = savedStateHandle.get<UUID>("category")
        set(value) {
            savedStateHandle["category"] = value
            savedStateHandle["other-account"] = null
            savedStateHandle["other-amount"] = BigDecimal.ZERO
            clearSplits()
            changed()
        }

    val preferredCategoryId
        get() = if (categoryId == null && otherAccountId == null) {
            appPreferenceAccessor.lastUsedCategoryId.let {
                if (it.isEmpty())
                    null
                else
                    it
            }
        } else categoryId
    val preferredAccountId
        get() = if (categoryId == null && otherAccountId == null) {
            appPreferenceAccessor.lastUsedTransferAccountId.let {
                if (it.isEmpty())
                    null
                else
                    it
            }
        } else categoryId

    var otherAccountId: UUID?
        get() = savedStateHandle.get<UUID>("other-account")
        set(value) {
            savedStateHandle["other-account"] = value
            savedStateHandle["category"] = null
            savedStateHandle["other-amount"] = _amount.value
            clearSplits()
            changed()
        }

    fun clearCategory() {
        savedStateHandle["category"] = null
        savedStateHandle["other-account"] = null
        clearSplits()
        changed()
    }

    var receiverId: UUID?
        get() = savedStateHandle.get<UUID>("receiver")
        set(value) {
            if (value != null && _receiverId.value == null && transactionPreferenceAccessor.transactionAutoFill && !editMode.value) {
                ///TODO: && !mIsScheduledTransaction
                fillReceiverData(value)
            }
            savedStateHandle["receiver"] = value
            changed()
        }

    private fun fillReceiverData(receiverId: UUID) {
        val transaction = database.transactionDao.getLatestTransactionForReceiver(receiverId)
        if (transaction != null) {
            val helper = AutoFillingFieldsHelper(transactionPreferenceAccessor.autoFillingFields)
            //Account
            if (!_accountChanged.value && (helper.allFields() || helper.account())) {
                if (_accountId.value != transaction.accountId) {
                    setNumber("")
                }
                this.accountId = transaction.accountId
            }
            //Amount
            if (_amount.value.compareTo(BigDecimal.ZERO) == 0 && (helper.allFields() || helper.amount())) {
                amount = transaction.amount
            }
            val interrupt =
                _categoryId.value != null || _otherAccountId.value != null || _projectId.value != null || _contact.value.isNotBlank() || _memo.value.isNotBlank()
            if (!interrupt) {
                if (!hasSplits) {
                    //Category
                    if (helper.allFields() || helper.category()) {
                        if (transaction.categoryId != null && _categoryId.value == null) {
                            this.categoryId = transaction.categoryId
                            if (transactionPreferenceAccessor.autoCorrectAmount) {
                                val c = category.value
                                amount =
                                    if (c is CategoryData.Category && c.value is CategoryUiModel.IncomeCategoryUiModel) {
                                        amount.abs()
                                    } else {
                                        amount.abs().negate()
                                    }
                            }
                        } else if (transaction.otherTransactionId != null && _otherAccountId.value == null) {
                            val otherTransaction =
                                database.transactionDao[transaction.otherTransactionId!!]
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
                        currency.setPreserveDecimals(appPreferenceAccessor.preserveDecimals)
                        if (splits.isNotEmpty()) {
                            clearSplits()
                            _splits.update {
                                splits.map {
                                    splitDataModelFactory.from(
                                        it,
                                        currency,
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
                //Images
                val localImages = readImages(transaction.id)
                savedStateHandle["images"] =
                    localImages.map { it as TransactionImageData.Image }.map {
                        TransactionImageData.Add(it.data, it.note)
                    }
            }
        }
    }

    var projectId: UUID?
        get() = savedStateHandle.get<UUID>("project")
        set(value) {
            savedStateHandle["project"] = value
            clearSplits()
            changed()
        }

    val preferredProjectId
        get() = if (projectId == null) {
            appPreferenceAccessor.lastUsedProjectId.let {
                if (it.isEmpty())
                    null
                else
                    it
            }
        } else projectId

    fun setUseLocation(value: Boolean) = savedStateHandle.set("use-location", value)

    fun setCanTrackLocation(value: Boolean) {
        Log.d("TransactionEditViewModel1", "setCanTrackLocation $value")
        savedStateHandle.set("can-track-location", value)
    }

    fun setManualLocation(latitude: Double, longitude: Double) {
        savedStateHandle["location-data"] = LocationData.ManualValue(latitude, longitude)
        changed()
    }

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
        changed()
    }

    fun generateNumber() {
        viewModelScope.launch {
            setNumber(getNextNumber(_accountId.first()))
        }
    }

    private fun getNextNumber(accountId: UUID): String {
        val numberText = database.transactionDao.getLatestNumber(accountId)
        if (!numberText.isNullOrBlank()) {
            try {
                val number = numberText.toInt() + 1
                return number.toString()
            } catch (ignored: NumberFormatException) {
            }
            return numberText
        }
        return "1"
    }

    fun addTag(value: String) {
        savedStateHandle["tags"] = _tags.value + listOf(value)
        changed()
    }

    fun removeTag(value: String) {
        savedStateHandle["tags"] = _tags.value - setOf(value)
        changed()
    }

    val useContacts get() = transactionPreferenceAccessor.useContacts

    /**
     * Splits
     */
    val splitsSum = combine(_accountFlow, _amount, splits) { account, amount, splits ->
        val sum = splits.sumOf { it.amount.value }

        //Calculating extra
        val extra = amount.subtract(sum)
        val hasExtra = extra != BigDecimal.ZERO && extra.abs() > BigDecimal.valueOf(1e-6)

        val exceeded = (amount > BigDecimal.ZERO && hasExtra && extra < BigDecimal.ZERO
                || amount < BigDecimal.ZERO && hasExtra && extra > BigDecimal.ZERO)

        when {
            splits.isEmpty() || !hasExtra -> SplitSumAmount.Normal(account.currency.amountToText(sum))
            exceeded -> SplitSumAmount.Exceed(
                account.currency.amountToText(sum),
                account.currency.amountToText(extra.abs()),
                extra
            )

            else -> SplitSumAmount.NotAssigned(
                account.currency.amountToText(sum),
                account.currency.amountToText(extra.abs()),
                extra
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), SplitSumAmount.Normal(""))

    fun editSplit(
        splitId: UUID,
        categoryId: UUID?,
        projectId: UUID?,
        amount: BigDecimal,
        memo: String
    ) {
        viewModelScope.launch {
            val category = categoryId?.let { database.categoryDao[it] }
            val project = projectId?.let { database.projectDao[it] }
            val currency = _accountFlow.first().currency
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
                                        Amount.IncomeAmount(currency.amountToText(amount), amount)
                                    else
                                        Amount.ExpenseAmount(currency.amountToText(amount), amount),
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
                                splitId,
                                categoryUiModelFactory.from(category),
                                project?.let { ProjectUiModel(it.id, it.fullName ?: it.name) },
                                if (amount > BigDecimal.ZERO || amount.abs().toDouble() < 1e-6)
                                    Amount.IncomeAmount(currency.amountToText(amount), amount)
                                else
                                    Amount.ExpenseAmount(currency.amountToText(amount), amount),
                                memo
                            )
                        )
                    )
                }
            }
            changed()
        }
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

    private fun clearSplits() {
        _splits.update { list ->
            if (list.isNotEmpty() && list.any { it.state != SplitState.Delete })
                changed()
            list
                .filter { it.state == SplitState.Add }
                .map { it.copy(state = SplitState.Delete) }
        }
    }

    /**
     * Images
     */
    fun addImage(bytes: ByteArray) {
        Log.d("", "Adding new image")
        val image = TransactionImageData.Add(bytes, "")
        savedStateHandle["images"] = _images.value + listOf(image)
        changed()
    }

    fun deleteImages(images: List<TransactionImageData>) {
        savedStateHandle["images"] = _images.value.mapNotNull {
            if (!images.contains(it))
                it
            else when (it) {
                is TransactionImageData.Remove -> it
                is TransactionImageData.Image -> {
                    TransactionImageData.Remove(it.id)
                    changed()
                }

                is TransactionImageData.Add -> null
            }
        }
    }

    private fun saveImages(transactionId: UUID) {
        _images.value.forEach { image ->
            when (image) {
                is TransactionImageData.Add -> database.transactionDao.add(
                    TransactionImage(
                        transactionId = transactionId,
                        image = image.data,
                        note = image.note.ifBlank { null }
                    )
                )

                is TransactionImageData.Remove -> database.transactionDao.removeImage(image.id)
                else -> {}
            }
        }
    }

    /**
     * Save transaction
     */
    var isCurrencyTransfer: Boolean = false
        private set

    fun save() {
        val mIsScheduledTransaction = false
        val mEditAndExecute = false
        val mTransactionId = _id.value
        val mIsDuplicate = _duplicate.value

        database.runInTransaction {
            val oldTransaction =
                if (mTransactionId.isNotEmpty() && !mIsDuplicate && !mEditAndExecute) database.transactionDao[mTransactionId] else null
            val oldTransactionNotification = ModelFactory.toNotification(database, oldTransaction)
            val transactionId: UUID
            if (transactionPreferenceAccessor.autoCorrectAmount) {
                category.value?.let {
                    amount =
                        if (it is CategoryData.Category && it.value is CategoryUiModel.IncomeCategoryUiModel) {
                            amount.abs()
                        } else {
                            amount.abs().negate()
                        }
                }
            }
            if (!mIsScheduledTransaction || mEditAndExecute) {
                transactionId = saveTransaction()
                saveSplits(transactionId)
            } else {
                TODO("Not implemented")
//                transactionId = saveScheduledTransaction()
//                saveScheduledSplits(transactionId)
            }
            if (!mIsScheduledTransaction || mEditAndExecute) {
                val transaction = database.transactionDao[transactionId]
                //updating location
                saveLocation(transactionId)
                if (transaction?.otherTransactionId != null)
                    saveLocation(transaction.otherTransactionId!!)

                //Updating images
                saveImages(transactionId)
                if (transaction?.otherTransactionId != null) {
                    saveImages(transaction.otherTransactionId!!)
                }
                val newTransactionNotification = ModelFactory.toNotification(database, transaction)
                GlobalBus.post(
                    TransactionNotificationPair(
                        oldTransactionNotification,
                        newTransactionNotification
                    )
                )
            }

            ///TODO: Schedule processing
//            if (mIsScheduledTransaction) {
//                val id = if (mEditAndExecute) mTransactionId else transactionId
//                val scheduledTransaction =
//                    mDatabase.scheduledTransactionDao[id] ?: return@runInTransaction
//                val otherScheduledTransaction = mDatabase.scheduledTransactionDao.getOther(id)
//                var scheduledSplits: MutableList<ScheduledSplit> = ArrayList()
//                if (mEditAndExecute) {
//                    for ((_, amount1, projectId, categoryId, memo) in mDatabase.transactionDao.getSplits(
//                        transactionId
//                    )) {
//                        val scheduledSplit = ScheduledSplit()
//                        scheduledSplit.amount = amount1
//                        scheduledSplit.categoryId = categoryId
//                        scheduledSplit.projectId = projectId
//                        scheduledSplit.memo = memo
//                        scheduledSplit.transactionId = mTransactionId
//                        scheduledSplits.add(scheduledSplit)
//                    }
//                    scheduledTransaction.skip(mDatabase, otherScheduledTransaction)
//                } else {
//                    scheduledSplits =
//                        mDatabase.scheduledTransactionDao.getSplits(id).toMutableList()
//                }
//
//                //Updating history
//                val editMode =
//                    if (mEditAndExecute) ScheduleEditHistory.EditAndExecute else if (mTransactionId.isNotEmpty()) ScheduleEditHistory.Edit else ScheduleEditHistory.Create
//                if (mEditAndExecute) {
//                    mDatabase.transactionDao[transactionId]?.let { transaction ->
//                        scheduledTransaction.accountId = transaction.accountId
//                        scheduledTransaction.amount = transaction.amount
//                        scheduledTransaction.memo = transaction.memo
//                        scheduledTransaction.contact = transaction.contact
//                        scheduledTransaction.receiverId = transaction.receiverId
//                        scheduledTransaction.categoryId = transaction.categoryId
//                        scheduledTransaction.projectId = transaction.projectId
//                        scheduledTransaction.isConfirmed = transaction.isConfirmed
//                        scheduledTransaction.number = transaction.number
//                        if (otherScheduledTransaction != null && transaction.otherTransactionId != null)
//                            mDatabase.transactionDao[transaction.otherTransactionId!!]?.let { otherTransaction ->
//                                otherScheduledTransaction.accountId = otherTransaction.accountId
//                                otherScheduledTransaction.amount = otherTransaction.amount
//                                otherScheduledTransaction.memo = otherTransaction.memo
//                                otherScheduledTransaction.contact = otherTransaction.contact
//                                otherScheduledTransaction.receiverId = otherTransaction.receiverId
//                                otherScheduledTransaction.categoryId = otherTransaction.categoryId
//                                otherScheduledTransaction.projectId = otherTransaction.projectId
//                                otherScheduledTransaction.isConfirmed = otherTransaction.isConfirmed
//                                otherScheduledTransaction.number = otherTransaction.number
//                            }
//                    }
//                }
//                scheduledTransaction.updateHistory(
//                    mDatabase,
//                    otherScheduledTransaction,
//                    scheduledSplits,
//                    editMode,
//                    increaseTime = false
//                )
//                if (mEditAndExecute && scheduledTransaction.isNothingToExecute()) {
//                    scheduledTransaction.updateHistory(
//                        mDatabase,
//                        otherScheduledTransaction,
//                        scheduledSplits,
//                        ScheduleEditHistory.NothingToExecute,
//                        increaseTime = true
//                    )
//                }
//            }
            //        mHasChangedData.setValue(false);
        }
        discardChanges()
    }

    fun confirmTransfer(destAmount: BigDecimal) {
        savedStateHandle["other-amount"] = destAmount
        save()
    }

    private fun saveTransaction(): UUID {
        //updating balance
        ///TODO: mEditAndExecute
        var accountBalance = account.value.balance.value
        var otherAccountBalance = _otherAccountId.value?.let { database.accountDao.getBalance(it) }
        if (editMode.value) {// && !mEditAndExecute) {
            val oldTransaction = database.transactionDao[_id.value]
            if (oldTransaction!!.accountId != _accountId.value) {
                //Changed transaction account
                val oldAccount = database.accountDao[oldTransaction.accountId]
                if (oldAccount!!.balance == null) {
                    oldAccount.balance = database.accountDao.getBalance(oldAccount.id)
                }
                oldAccount.balance = oldAccount.balance!!.subtract(oldTransaction.amount)
                database.accountDao.update(oldAccount)
            } else {
                //The same account
                accountBalance = accountBalance.subtract(oldTransaction.amount)
            }
            if (oldTransaction.otherTransactionId != null) {
                //Edited transfer - need to update other account balance
                val oldOtherTransaction =
                    database.transactionDao[oldTransaction.otherTransactionId!!]
                if (oldOtherTransaction != null) {
                    if (oldOtherTransaction.accountId != _otherAccountId.value) {
                        database.accountDao[oldOtherTransaction.accountId]?.let {
                            it.balance = database.accountDao.getBalance(it.id)
                                .subtract(oldOtherTransaction.amount)
                            database.accountDao.update(it)
                        }
                    } else {
                        otherAccountBalance =
                            otherAccountBalance?.subtract(oldOtherTransaction.amount)
                    }
                    if (_otherAccountId.value == null) {
                        //removing transaction when changing transfer to transaction
                        oldOtherTransaction.otherTransactionId =
                            null //preventing removal of initial transaction
                        database.transactionDao.removeTransaction(oldOtherTransaction)
                        oldTransaction.otherTransactionId = null
                        database.transactionDao.update(oldTransaction)
                    }
                }
            }
        }
        accountBalance = accountBalance.add(_amount.value)
        database.accountDao.updateBalance(_accountId.value, accountBalance)
        var otherTransaction: Transaction? = null
        if (_otherAccountId.value != null) {
            otherTransaction =
                    ///TODO: mEditAndExecute
                if (editMode.value)// && !mEditAndExecute)
                    database.transactionDao.getOther(_id.value) ?: Transaction()
                else
                    Transaction()
            //            otherTransaction.setReceiverId(null);
            otherTransaction.receiverId = _receiverId.value
            otherTransaction.date = date.value.value
            otherTransaction.accountId = _otherAccountId.value!!
//            if (mOtherAccount!!.currencyId != mCurrency!!.id) {
            if (isCurrencyTransfer) {
                val otherAmount = (_otherAmount.value ?: _amount.value).abs()
                    .multiply(BigDecimal.valueOf(_amount.value.negate().signum().toLong()))
                otherTransaction.amount = otherAmount
            } else {
                otherTransaction.amount = _amount.value.negate()
            }
            otherTransaction.categoryId = null
            otherTransaction.projectId = _projectId.value
            otherTransaction.isConfirmed = _confirmed.value
            otherTransaction.memo = _memo.value.trim { it <= ' ' }.ifBlank { null }
            otherTransaction.contact = _contact.value.ifBlank { null }
            otherAccountBalance = otherAccountBalance?.add(otherTransaction.amount)
            database.accountDao.updateBalance(_otherAccountId.value!!, otherAccountBalance!!)
        }
        //Saving transaction
        val transaction =
            ///TODO: mEditAndExecute
            if (editMode.value)// && !mEditAndExecute)
                database.transactionDao[_id.value]
            else
                Transaction()

        transaction!!.apply {
            date = this@TransactionEditViewModel1.date.value.value
            receiverId = _receiverId.value
            amount = _amount.value
            accountId = _accountId.value
            categoryId = _categoryId.value
            projectId = _projectId.value
            isConfirmed = _confirmed.value
            number = _number.value.ifBlank { null }
            memo = _memo.value.trim { it <= ' ' }.ifBlank { null }
            contact = _contact.value.ifBlank { null }
        }
        if (transaction.id.isNotEmpty()) {
            database.transactionDao.update(transaction)
        } else {
            database.transactionDao.add(transaction)
        }
        processTransactionTags(transaction.id)
        //Saving other transaction
        if (otherTransaction != null) {
            if (otherTransaction.id.isNotEmpty()) {
                database.transactionDao.update(otherTransaction)
            } else {
                //Created new other transaction, making link
                otherTransaction.otherTransactionId = transaction.id
                database.transactionDao.add(otherTransaction)
                transaction.otherTransactionId = otherTransaction.id
                database.transactionDao.update(transaction)
            }
            processTransactionTags(otherTransaction.id)
        } else if (editMode.value) {// && !mEditAndExecute) { ///TODO: mEditAndExecute
            transaction.otherTransactionId = null
            database.transactionDao.update(transaction)
        }
        GlobalBus.post(UpdateAllWidgetsNotification())
        GlobalBus.post(DataChangeNotification("Transaction", transaction))
        if (otherTransaction != null) {
            GlobalBus.post(DataChangeNotification("Transaction", otherTransaction))
        }
        return transaction.id
    }

    private fun processTransactionTags(transactionId: UUID) {
        val tagsToSave: Set<String> = HashSet(_tags.value)
        val currentTags = database.tagDao.getTags(transactionId)
        //Removing tags
        for (tag in currentTags) {
            if (!tagsToSave.contains(tag)) {
                database.tagDao.removeTag(transactionId, tag)
                //Removing unused tags
//                if (mDatabase.getTagDao().isTagNotUsing(tag)) {
//                    mDatabase.getTagDao().removeTag(tag);
//                }
            }
        }
        //Adding new tags
        val allTags = database.tagDao.allTags
        for (tag in tagsToSave) {
            if (!currentTags.contains(tag)) {
                if (!allTags.contains(tag)) database.tagDao.add(Tag(tag))
                database.tagDao.addTag(transactionId, tag)
            }
        }
    }

    private fun saveSplits(transactionId: UUID) {
        val dao = database.transactionDao
        for (split in _splits.value) {
            val entity = when (split.state) {
                SplitState.Add -> {
                    Split(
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
            entity?.let { GlobalBus.post(DataChangeNotification("Split", it)) }
        }
    }

    private fun saveLocation(transactionId: UUID) {
        val oldLocation = database.transactionDao.getLocation(transactionId)
            ?: TransactionLocation(transactionId = transactionId)
        when (val locationData = _locationData.value) {
            is LocationData.Removed,
            is LocationData.NoLocation -> database.transactionDao.removeLocation(
                transactionId
            )

            else -> {
                oldLocation.apply {
                    if (locationData is LocationData.ManualValue) {
                        latitude = locationData.lat
                        longitude = locationData.lon
                        accuracy = .0
                        altitude = null
                        altitudeAccuracy = null
                        locationSource = LocationSourceEnum.Manual
                    } else if (locationData is LocationData.Value) {
                        latitude = locationData.lat
                        longitude = locationData.lon
                        accuracy = locationData.acc
                        altitude = locationData.alt
                        altitudeAccuracy = locationData.altAcc
                        locationSource = LocationSourceEnum.parse(locationData.source)
                    }
                }
                if (oldLocation.id.isEmpty())
                    database.transactionDao.add(oldLocation)
                else
                    database.transactionDao.update(oldLocation)
            }
        }
    }

    private fun readImages(transactionId: UUID): List<TransactionImageData> {
        val images = ArrayList<TransactionImageData>()
        val cursor = database.query(
            "SELECT TransactionImageID, length(Image), Note FROM TransactionImage WHERE ParentTransactionTransactionID=?",
            arrayOf(transactionId.asString())
        )
        while (cursor.moveToNext()) {
            val id = cursor.getUUID(0)!!
            val image = TransactionImageData.Image(
                id = id,
                data = readImage(id, cursor.getInt(1)),
                note = cursor.getStringOrNull(2) ?: ""
            )
            images.add(image)
        }
        return images
    }

    private fun readImage(imageId: UUID, size: Int): ByteArray {
        //Reading with 1Mb buffer
        val image = ByteArray(size)
        var start = 0
        while (start < size) {
            val length = min(1024 * 1024, size - start)
            val cursor = database.query(
                "SELECT substr(Image,?,?) FROM TransactionImage WHERE TransactionImageID=?",
                arrayOf(start + 1, length, imageId.asString())
            )
            cursor.moveToNext()
            val blob = cursor.getBlob(0)
            System.arraycopy(blob, 0, image, start, blob.size)
            start += length
        }
        return image
    }

    val fieldsOrder = transactionPreferenceAccessor.fieldsOrderFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(1000),
            transactionPreferenceAccessor.fieldsOrder
        )

    fun setFieldsOrder(value: List<String>) {
        transactionPreferenceAccessor.fieldsOrder = value
    }

    fun handleReceiptInfo(receipt: ReceiptInfo) {
        if (receipt is ReceiptInfo.Error) {
            /// TODO: Show error
//                AlertDialog.Builder(requireContext())
//                    .setTitle(R.string.qrcode_error)
//                    .setMessage(receipt.getError(requireContext()))
//                    .setPositiveButton(R.string.dialog_ok, null)
//                    .show()
        } else {
            // Transaction
            val sign = if (receipt.type == 1) -1 else 1
            val amount = BigDecimal.valueOf(receipt.amount * sign)
            savedStateHandle["date"] = receipt.date
                .toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime()
            savedStateHandle["amount"] = amount
            // Splits
            scanSplits(receipt)
        }
    }

    private fun scanSplits(receiptInfo: ReceiptInfo) {
        if (!transactionPreferenceAccessor.fillSplitsFromReceipt)
            return
        val login = transactionPreferenceAccessor.fnsLogin
        val password = transactionPreferenceAccessor.fnsPassword

        if (login.isNullOrEmpty() || password.isNullOrEmpty()) {
            /// TODO: Show error
//            AlertDialog.Builder(requireContext())
//                .setTitle(R.string.receipt_no_fns_login_title)
//                .setMessage(R.string.receipt_no_fns_login_message)
//                .setPositiveButton(R.string.prefs_trn_scan_receipt_fns_login) { _, _ ->
//                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("mwapp://prefs/transactions_preferences?scrollTo=fns_login_key")).apply {
//                        // Deep link mwapp://prefs/transactions_preferences
//                        // or navigate to PrefsScreen.TransactionsScreen.route
//                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
//                    })
//                }
//                .setNegativeButton(R.string.dialog_cancel, null)
//                .show()
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val svc = ReceiptInfoService()
            val sessionResult = suspend { svc.login(login, password) }.retry(3)
            if (sessionResult is ReceiptInfoService.NetworkResult.Error) {
                /// TODO: Show error
//                receiptError(
//                    requireContext().getString(
//                        R.string.receipt_error_login,
//                        sessionResult.getMessage(requireContext())
//                    )
//                )
                return@launch
            }

            val sessionId = (sessionResult as ReceiptInfoService.NetworkResult.Success).data
            val ticketResult =
                suspend { svc.getTicket(sessionId, receiptInfo.qr) }.retry(4)
            if (ticketResult is ReceiptInfoService.NetworkResult.Error) {
                /// TODO: Show error
//                receiptError(
//                    requireContext().getString(
//                        R.string.receipt_error_ticket,
//                        ticketResult.getMessage(requireContext())
//                    )
//                )
                return@launch
            }
            val ticket = (ticketResult as ReceiptInfoService.NetworkResult.Success).data
            if (ticket.isBlank()) {
                /// TODO: Show error
//                AlertDialog.Builder(requireContext())
//                    .setTitle(R.string.receipt_not_found_title)
//                    .setMessage(R.string.receipt_not_found_message)
//                    .setNeutralButton(R.string.dialog_ok, null)
//                    .show()
                return@launch
            }

            val receiptResult =
                suspend { svc.getReceipt(sessionId, ticket) }.retry(4)
            if (receiptResult is ReceiptInfoService.NetworkResult.Error) {
                /// TODO: Show error
//                receiptError(
//                    requireContext().getString(
//                        R.string.receipt_error_details,
//                        receiptResult.getMessage(requireContext())
//                    )
//                )
                return@launch
            }
            val receipt = (receiptResult as ReceiptInfoService.NetworkResult.Success).data
            if (receipt.items == null) {
                /// TODO: Show error
//                AlertDialog.Builder(requireContext())
//                    .setTitle(R.string.receipt_no_data_title)
//                    .setMessage(R.string.receipt_no_data_message)
//                    .setNeutralButton(R.string.dialog_ok, null)
//                    .show()
                return@launch
            }

            clearSplits()
            for (item in receiptResult.data.items) {
                editSplit(
                    splitId = UUID.randomUUID(),
                    categoryId = null,
                    projectId = null,
                    amount = BigDecimal(item.sum),
                    memo = """${item.price} x ${item.quantity}
${item.name}"""
                )
            }
        }
    }

    private fun receiptError(message: String) {
        /// TODO: Show error
//        lifecycleScope.launch(Dispatchers.Main) {
//            AlertDialog.Builder(requireContext())
//                .setTitle(R.string.receipt_error_title)
//                .setMessage(message)
//                .setNeutralButton(R.string.dialog_ok, null)
//                .show()
//        }
    }

    override fun onCleared() {
        super.onCleared()
        eventsReceiver.unsubscribe()
    }

    init {
        viewModelScope.launch {
            combine(_id, _duplicate) { id, duplicate ->
                Pair(id, duplicate)
            }.collect { (id, duplicate) ->
                val transaction =
                    if (id.isNotEmpty()) database.transactionDao.getFlow(id).first() else null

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
                savedStateHandle["use-location"] =
                    transactionPreferenceAccessor.useLocationByDefault
                savedStateHandle["confirmed"] = transaction?.isConfirmed ?: false
                savedStateHandle["memo"] = transaction?.memo?.removeLineBreaks() ?: ""
                savedStateHandle["number"] = if (!duplicate && transaction != null)
                    transaction.number ?: ""
                else if (transactionPreferenceAccessor.generateTransactionNumber)
                    getNextNumber(_accountId.first())
                else
                    ""
                savedStateHandle["contact"] = transaction?.contact ?: ""
                if (transaction != null) {
                    val splits = database.transactionDao.getSplits(id)
                    val currency = database.currencyDao.getForAccount(transaction.accountId)
                        ?: Currency.UNKNOWN
                    currency.setPreserveDecimals(appPreferenceAccessor.preserveDecimals)
                    _splits.update { splits.map { splitDataModelFactory.from(it, currency) } }
                    savedStateHandle["tags"] = database.tagDao.getTags(id)
                    if (!duplicate) {
                        savedStateHandle["location-data"] =
                            database.transactionDao.getLocation(id)?.let { LocationData.from(it) }
                                ?: LocationData.NoLocation

                        savedStateHandle["images"] = readImages(id)
                    }
                }
            }
        }

        viewModelScope.launch {
            combine(
                editMode,
                _duplicate,
                _locationData.map { it is LocationData.Removed }
                    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)
            ) { editMode, duplicate, removed -> (!editMode || duplicate) && !removed }
                .onEach { Log.d("TransactionEditViewModel1", "onEach combine $it") }
                .filter { it }
                .flatMapLatest {
                    combine(
                        editMode,
                        _duplicate,
                        _useLocation
                    ) { p1, p2, p3 -> (!p1 || p2) && p3 }
                }
                .onEach {
                    if (!it)
                        savedStateHandle["location-data"] = LocationData.NoLocation
                    Log.d("TransactionEditViewModel1", "onEach filter $it")
                }
                .combine(_locationData.map { it is LocationData.ManualValue }
                    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1000), false)
                ) { autoCollect, isManual -> autoCollect && !isManual }
                .combine(_canTrackLocation) { autoCollectAndNotManual, canTrack -> autoCollectAndNotManual && canTrack }
                .flatMapLatest {
                    Log.d("TransactionEditViewModel1", "flatMapLatest $it")
                    if (it) locationObserver.locations else flowOf(null)
                }
                .onEach { Log.d("TransactionEditViewModel1", "onEach location $it") }
                .filterNotNull()
                .collect {
                    Log.d("TransactionEditViewModel1", "provider=${it.provider}")
                    savedStateHandle["location-data"] = LocationData.from(it)
                }
        }

        viewModelScope.launch {
            combine(_accountFlow, _otherAccountId) { account, otherId ->
                if (otherId == null) {
                    false
                } else {
                    val otherCurrency = database.currencyDao.getForAccount(otherId)
                    otherCurrency?.id != account.currency.id
                }
            }.collect {
                isCurrencyTransfer = it
            }
        }

        viewModelScope.launch {
            _locationData.collect { Log.d("TransactionEditViewModel1", "LocationData=$it") }
        }

        eventsReceiver.subscribe<ReceiptInfo.Success> {
            Log.d("", "Receipt info within TransactionEditViewModel1 $it")
            handleReceiptInfo(it)
        }

        Log.d("", "TransactionEditViewModel1 init")
    }
}