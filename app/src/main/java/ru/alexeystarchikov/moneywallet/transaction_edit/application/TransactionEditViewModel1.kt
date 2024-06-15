package ru.alexeystarchikov.moneywallet.transaction_edit.application

import android.location.Location
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.ProjectUiModel
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.CategoryData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.ProjectData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitDataModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitSumAmount
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.SplitUiModel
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

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionEditViewModel1 @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val database: MoneyWalletDatabase,
    private val transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val memoProcessor: MemoProcessor,
    private val locationObserver: LocationObserver,
    private val categoryUiModelFactory: CategoryUiModelFactory
) : ViewModel() {
    private val _id = savedStateHandle.getStateFlow("id", emptyGuid())
    private val _hasChanges = savedStateHandle.getStateFlow("changed", false)
    private val _duplicate = savedStateHandle.getStateFlow("duplicate", false)
    private val _date = savedStateHandle.getStateFlow("date", LocalDateTime.now())
    private val _dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)
    private val _timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
    private val _amount = savedStateHandle.getStateFlow("amount", BigDecimal.ZERO)
    private val _destAmount = savedStateHandle.getStateFlow("dest-amount", BigDecimal.ZERO)
    private val _accountId = savedStateHandle.getStateFlow("account", emptyGuid())
    private val _accountFlow = _accountId
        .map {
            if (it.isEmpty())
                appPreferenceAccessor.lastUsedAccountId
            else
                it
        }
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
    private val _location = savedStateHandle.getStateFlow<Location?>("location", null)
    private val _memo = savedStateHandle.getStateFlow("memo", "")
    private val _contact = savedStateHandle.getStateFlow("contact", "")
    private val _tags = savedStateHandle.getStateFlow("tags", emptyList<String>())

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
    val receiver = _receiverId
        .map {
            if (it != null) database.receiverDao[it]?.let { receiver ->
                ReceiverUiModel.SimpleReceiverUiModel(receiver.id, receiver.name)
            } else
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
    val useLocation = _useLocation
    val canTrackLocation = _canTrackLocation
    val memoText = _memo
    val contactText = _contact
    val tags = _tags.map { it.toImmutableList() }
    val allTags = database.tagDao.allTagsFlow.map { it.toImmutableList() }
    val hasChanges = _hasChanges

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

    var accountId: UUID
        get() = savedStateHandle.get<UUID>("account") ?: emptyGuid()
        set(value) {
            savedStateHandle["account"] = value
            changed()
        }

    var categoryId: UUID?
        get() = savedStateHandle.get<UUID>("category")
        set(value) {
            savedStateHandle["category"] = value
            savedStateHandle["other-account"] = null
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
            savedStateHandle["receiver"] = value
            changed()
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

    fun setUseLocation(value: Boolean) {
        savedStateHandle["use-location"] = value
        changed()
    }

    fun setCanTrackLocation(value: Boolean) = savedStateHandle.set("can-track-location", value)
    fun setConfirmed(value: Boolean) {
        savedStateHandle["confirmed"] = value
        changed()
    }

    fun setMemo(value: String) {
        savedStateHandle["memo"] = value
        changed()
    }

    fun setContact(value: String) {
        savedStateHandle["contact"] = value
        changed()
    }

    fun addTag(value: String) {
        savedStateHandle["tags"] = _tags.value + listOf(value)
        changed()
    }

    fun removeTag(value: String) {
        savedStateHandle["tags"] = _tags.value - setOf(value)
        changed()
    }

    val useContacts = transactionPreferenceAccessor.useContacts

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
     * Save transaction
     */
    var isCurrencyTransfer: Boolean = false
        private set

    fun save() {
        //
    }

    fun confirmTransfer(destAmount: BigDecimal) {
        savedStateHandle["dest-amount"] = destAmount
        save()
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
                savedStateHandle["account"] = transaction?.accountId ?: emptyGuid()
                savedStateHandle["amount"] = transaction?.amount ?: BigDecimal.ZERO
                if (transaction?.otherTransactionId != null) {
                    database.transactionDao[transaction.otherTransactionId!!]?.let {
                        savedStateHandle["dest-amount"] = it.amount
                    }
                }
                savedStateHandle["category"] = transaction?.categoryId
                savedStateHandle["other-account"] = transaction?.otherTransactionId?.let {
                    database.transactionDao[it]?.accountId
                }
                savedStateHandle["receiver"] = transaction?.receiverId
                savedStateHandle["project"] = transaction?.projectId
                savedStateHandle["use-location"] =
                    transactionPreferenceAccessor.useLocationByDefault && id.isEmpty()
                savedStateHandle["can-track-location"] = false
                savedStateHandle["confirmed"] = transaction?.isConfirmed ?: false
                savedStateHandle["memo"] = transaction?.memo ?: ""
                savedStateHandle["contact"] = transaction?.contact ?: ""
                savedStateHandle["tags"] = database.tagDao.getTags(id)
                if (transaction != null) {
                    val splits = database.transactionDao.getSplits(id)
                    _splits.update { _ ->
                        splits.map {
                            val c =
                                if (it.categoryId != null) database.categoryDao[it.categoryId] else null
                            val p =
                                if (it.projectId != null) database.projectDao[it.projectId] else null
                            SplitDataModel(
                                state = SplitState.NoChanges,
                                item = SplitUiModel(
                                    id = it.id,
                                    category = categoryUiModelFactory.from(c),
                                    project = if (p != null)
                                        ProjectUiModel(p.id, p.fullName ?: p.name)
                                    else
                                        null,
                                    amount = Amount.ExpenseAmount("", it.amount)
                                )
                            )
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            combine(_canTrackLocation, _useLocation) { track, use -> track && use }
                .flatMapLatest { if (it) locationObserver.locations else flowOf(null) }
                .filterNotNull()
                .collect { savedStateHandle["location"] = it }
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
    }
}