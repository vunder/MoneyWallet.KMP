package ru.alexeystarchikov.moneywallet.accounts.application

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.insertSeparators
import androidx.paging.map
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountTransactionUiModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.preferences.transactions.domain.TransactionsUseCasesFactory
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class AccountDetailsViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val savedStateHandle: SavedStateHandle,
    private val transactionPrefsAccessor: TransactionPreferenceAccessor,
    private val memoProcessor: MemoProcessor,
    private val applicationPrefsAccessor: ApplicationPreferenceAccessor,
    private val accountUiModelFactory: AccountUiModelFactory,
    private val useCasesFactory: TransactionsUseCasesFactory,
    private val dashboardStorage: DashboardTotalsStorage
) : ViewModel() {
    private val _accountIdFlow = MutableStateFlow(emptyGuid())
    private val _searchPattern = savedStateHandle.getStateFlow("search", "")
    private val _interpolatedSearchPattern = _searchPattern.debounce(400).distinctUntilChanged()
    private val _selectedIds = savedStateHandle.getStateFlow("selected_ids", emptyList<String>())
    private val _forceAccountUpdate = MutableStateFlow(0)
    private val _forceTransactionsUpdate = MutableStateFlow(0)

    private val _accountFlow = _accountIdFlow
        .filter { it.isNotEmpty() }
        .flatMapLatest { id -> database.accountRepo.allWithBalance.map { list -> list.firstOrNull { it.id == id } } }
        .filterNotNull()
        .combine(database.currencyRepo.observeAll) { account, currencies ->
            account to (currencies.firstOrNull { it.id == account.currencyId } ?: Currency.UNKNOWN)
        }
        .onEach {
            it.second.setPreserveDecimals(applicationPrefsAccessor.preserveDecimals)
        }

    val accountRaw = _accountFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, AccountWithCurrency().apply {
            account = Account(balance = BigDecimal.ZERO)
            currency = Currency.UNKNOWN
        })

    val accountFlow = combine(_accountFlow, _forceAccountUpdate) { account, _ -> account }
        .map { accountUiModelFactory.create(it.first, it.second) }
        .stateIn(viewModelScope, SharingStarted.Lazily, AccountUiModel.EMPTY)

    val searchText = _searchPattern
    val hasSearchText get() = _searchPattern.value.isNotEmpty()
    val searchModeFlow = _interpolatedSearchPattern.map { it.isNotEmpty() }
    val filter = savedStateHandle.getStateFlow("filter", TransactionFilterModeEnum.None)

    private val commonParameters = combine(
        _accountIdFlow.filter { it.isNotEmpty() },
        _interpolatedSearchPattern,
        filter
    ) { accountId, pattern, filter -> Triple(accountId, pattern, filter) }

    val transactions: Flow<PagingData<AccountTransactionUiModel>> = commonParameters
        .combine(_forceTransactionsUpdate) { source, _ -> source }
        .flatMapLatest {
            val factory = database.transactionDao.getForAccount(
                it.first,
                it.second,
                it.third
            )
            val config = PagingConfig(
                enablePlaceholders = true,
                pageSize = 100
            )
            Pager(
                config,
                pagingSourceFactory = factory.asPagingSourceFactory()
            ).flow.map { x -> x to (it.second.isEmpty() && it.third.isNone) }
        }
        .map { (pagingData, hasNoFilter) ->
            val dateFormat = SimpleDateFormat(
                transactionPrefsAccessor.dateFormat,
                Locale.getDefault()
            )
            val timeFormat = SimpleDateFormat(
                transactionPrefsAccessor.timeFormat,
                Locale.getDefault()
            )
            val dateProvider: ((Date) -> String) = { dateFormat.format(it) }
            val timeProvider: ((Date) -> String) =
                if (transactionPrefsAccessor.showTime) { date ->
                    timeFormat.format(date)
                } else { _ -> "" }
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
            val hasTagsField = fields.contains(TransactionTemplateFields.Tags)

            val accountData = _accountFlow.first()
            var balance = accountData.first.balance ?: BigDecimal.ZERO

            return@map if (transactionPrefsAccessor.groupTransactions)
                pagingData.map {
                    val model = AccountTransactionUiModel.DataUiModel.from(
                        it,
                        dayMonthProvider,
                        yearProvider,
                        dateProvider,
                        timeProvider,
                        memoProcessor,
                        balance = if (hasNoFilter) AccountBalance(
                            balance,
                            it.currency.amountToText(balance)
                        ) else null,
                        hasReceiver = hasReceiverField,
                        hasProject = hasProjectField,
                        hasMemo = hasMemoField,
                        hasTags = hasTagsField
                    )
                    balance = balance.minus(it.transaction.amount)
                    model
                }
                    .insertSeparators { before: AccountTransactionUiModel.DataUiModel?, after: AccountTransactionUiModel.DataUiModel? ->
                        if (after != null && before?.date?.dayMonth != after.date.dayMonth)
                            AccountTransactionUiModel.SeparatorUiModel(after.date.dayMonth.toString())
                        else
                            null
                    }
            else
                pagingData.map {
                    val model = AccountTransactionUiModel.DataUiModel.from(
                        it,
                        dayMonthProvider,
                        yearProvider,
                        dateProvider,
                        timeProvider,
                        memoProcessor,
                        balance = if (hasNoFilter) AccountBalance(
                            balance,
                            it.currency.amountToText(balance)
                        ) else null,
                        hasReceiver = hasReceiverField,
                        hasProject = hasProjectField,
                        hasMemo = hasMemoField,
                        hasTags = hasTagsField
                    ) as AccountTransactionUiModel
                    balance = balance.minus(it.transaction.amount)
                    model
                }

        }

    val selectedAmountText = combine(
        database.currencyRepo.mainCurrency,
        _selectedIds
    ) { currency, ids ->
        val amount = database.transactionDao.sumTransactions(ids.map { it.toUUID() })
        currency.amountToText(amount)
    }

    val filterPanelText = commonParameters
        .flatMapLatest {
            if (it.second.isBlank() && it.third.isNone)
                flowOf("" to 0)
            else
                combine(
                    database.currencyRepo.mainCurrency,
                    database.transactionDao.getSumForAccount(
                        it.first,
                        it.second,
                        it.third
                    ),
                    database.transactionDao.getCountForAccount(
                        it.first,
                        it.second,
                        it.third
                    )
                ) { currency, amount, count ->
                    currency.amountToText(amount) to count
                }
        }

    fun setSearchPattern(value: String) {
        savedStateHandle["search"] = value
    }

    fun setFilter(value: TransactionFilterModeEnum) {
        savedStateHandle["filter"] = value
    }

    fun clearFilter() {
        setFilter(TransactionFilterModeEnum.None)
    }

    fun clearSelectedIds() {
        savedStateHandle["selected_ids"] = emptyList<String>()
    }

    val selectionMode = _selectedIds.map { it.isNotEmpty() }
    val selectedIds = _selectedIds
        .map { it.map { i -> i.toUUID() } }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun triggerSelected(id: UUID) {
        savedStateHandle.get<List<String>>("selected_ids")?.let { list ->
            val set = list.toMutableSet()
            val key = id.asString()
            val updated = if (set.contains(key))
                set.remove(key)
            else
                set.add(key)
            if (updated)
                savedStateHandle["selected_ids"] = set.toList()
        }
    }

    val hasFilter
        get() = filter.value.isNotNone
    val hasFilterFlow = filter.map { it.isNotNone }

    val transactionOperations
        get() = applicationPrefsAccessor.transactionOperationsFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                applicationPrefsAccessor.transactionOperations
            )

    fun setAccountId(accountId: UUID) {
        _accountIdFlow.tryEmit(accountId)
    }

    fun maskSelectedAsConfirmed() {
        useCasesFactory.getConfirmTransactionsUseCase()(selectedIds.value)
        clearSelectedIds()
        _forceAccountUpdate.update { it + 1 }
    }

    fun deleteSelected() {
        useCasesFactory.getDeleteTransactionsUseCase()(selectedIds.value)
        clearSelectedIds()
    }

    fun clearReceiverForSelected() {
        useCasesFactory.getChangeReceiverUseCase()(null, selectedIds.value)
        clearSelectedIds()
    }

    fun changeReceiverForSelected(receiverId: UUID) {
        useCasesFactory.getChangeReceiverUseCase()(receiverId, selectedIds.value)
        clearSelectedIds()
    }

    fun changeCategoryForSelected(categoryId: UUID) {
        useCasesFactory.getChangeCategoryUseCase()(categoryId, selectedIds.value)
        clearSelectedIds()
    }

    fun clearProjectForSelected() {
        useCasesFactory.getChangeProjectUseCase()(null, selectedIds.value)
        clearSelectedIds()
    }

    fun changeProjectForSelected(projectId: UUID) {
        useCasesFactory.getChangeProjectUseCase()(projectId, selectedIds.value)
        clearSelectedIds()
    }

    fun clearTagsForSelected() {
        useCasesFactory.getChangeTagsUseCase()(emptyList(), selectedIds.value)
        clearSelectedIds()
    }

    fun changeTagsForSelected(tags: List<String>) {
        useCasesFactory.getChangeTagsUseCase()(tags, selectedIds.value)
        clearSelectedIds()
    }

    fun removeLocationForSelected() {
        val hasChanged = useCasesFactory.getRemoveLocationUseCase()(selectedIds.value)
        clearSelectedIds()
        if (hasChanged)
            _forceTransactionsUpdate.update { it + 1 }
    }

    fun deleteAccount(accountId: UUID, context: Context) =
        viewModelScope.launch {
            database.accountDao.getLive(accountId).firstOrNull()?.let { account ->
                val otherAccounts = database.accountDao.getRelatedAccounts(accountId)
                database.accountDao.remove(account)
                for (otherAccountId in otherAccounts) {
                    val otherAccountBalance = database.accountDao.getBalance(otherAccountId)
                    database.accountDao.updateBalance(otherAccountId, otherAccountBalance)
                }
                GlobalBus.post(DataChangeNotification("Account", account))
                DatabaseMaintenanceWorker.runManually(context)
                //Clearing "Review" data
                dashboardStorage.reset()
                WidgetHelper.updateAllWidgets(context)
            }
        }

    fun matchBalanceTo(account: Account, value: BigDecimal, memo: String) {
        account.balance = account.balance!!.add(value)
        database.accountDao.update(account)
        val transaction = Transaction()
        transaction.amount = value
        transaction.accountId = account.id
        transaction.isConfirmed = true
        transaction.date = Calendar.getInstance(Locale.getDefault()).time
        transaction.memo = memo
        database.transactionDao.add(transaction)
        GlobalBus.post(
            DataChangeNotification(
                "Transaction", transaction
            )
        )
        val newTransactionNotification = ModelFactory.toNotification(database, transaction)
        GlobalBus.post(
            TransactionNotificationPair(null, newTransactionNotification)
        )
    }
}
