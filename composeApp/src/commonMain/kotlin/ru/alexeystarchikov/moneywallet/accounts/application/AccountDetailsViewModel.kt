package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.compose.runtime.Stable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.insertSeparators
import androidx.paging.map
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.IO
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.format
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountInterestParameters
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountTransactionUiModel
import ru.alexeystarchikov.moneywallet.accounts.domain.GetAccountInterestInfoUseCase
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TransactionFilter
import ru.alexeystarchikov.moneywallet.dao.getCountForAccount
import ru.alexeystarchikov.moneywallet.dao.getForAccount
import ru.alexeystarchikov.moneywallet.dao.getSumForAccount
import ru.alexeystarchikov.moneywallet.dao.sumAccountTransactions
import ru.alexeystarchikov.moneywallet.dao.sumTransactions
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.SearchErrorHandler
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.buildFtsQuery
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SqlTableNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsUseCasesFactory
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.Uuid

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class, FormatStringsInDatetimeFormats::class)
@Stable
class AccountDetailsViewModel(
    private val database: IMoneyWalletDatabase,
    private val savedStateHandle: SavedStateHandle,
    private val transactionPrefsAccessor: TransactionPreferenceAccessor,
    applicationPrefsAccessor: ApplicationPreferenceAccessor,
    private val accountUiModelFactory: AccountUiModelFactory,
    private val useCasesFactory: TransactionsUseCasesFactory,
    private val dashboardStorage: DashboardTotalsStorage,
    private val getAccountInterestInfoUseCase: GetAccountInterestInfoUseCase,
    private val widgetHelper: WidgetHelper,
    private val backgroundWorkerHelper: BackgroundWorkerHelper,
    private val platform: Platform,
    crashLogger: CrashLogger
) : ViewModel() {
    private val sumForAccountErrorHandler =
        SearchErrorHandler(crashLogger, "AccountDetailsViewModel.getSumForAccount")
    private val countForAccountErrorHandler =
        SearchErrorHandler(crashLogger, "AccountDetailsViewModel.getCountForAccount")
    private val _accountIdFlow = savedStateHandle.getStateFlow("accountId", emptyGuid().asString())
    private val _searchPattern = savedStateHandle.getStateFlow("search", "")
    private val _interpolatedSearchPattern = _searchPattern
        .debounce { if (it.isBlank()) Duration.ZERO else 400.milliseconds }
        .map { it.trim() }
        .distinctUntilChanged()
    private val _selectedIds = savedStateHandle.getStateFlow("selected_ids", emptyList<String>())
    private val _forceAccountUpdate = MutableStateFlow(0)
    private val _forceTransactionsUpdate = MutableStateFlow(0)

    private val _accountFlow = _accountIdFlow
        .map { it.toUUID() }
        .filter { it.isNotEmpty() }
        .combine(_forceAccountUpdate) { id, _ -> id }
        .flatMapLatest { database.accountDao.getLive(it) }
        .filterNotNull()
        .combine(database.currencyRepo.observeAll) { account, currencies ->
            if (account.balance == null)
                account.balance = database.accountDao.getBalance(account.id)
            account to (currencies.firstOrNull { it.id == account.currencyId } ?: Currency.UNKNOWN)
        }

    val accountRaw = _accountFlow
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            Account(balance = BigDecimal.zero()) to Currency.UNKNOWN
        )

    val accountFlow = _accountFlow
        .map { accountUiModelFactory.create(it.first, it.second) }
        .stateIn(viewModelScope, SharingStarted.Lazily, AccountUiModel.EMPTY)

    val searchText = _searchPattern
    val hasSearchText get() = _searchPattern.value.isNotEmpty()
    val searchModeFlow = _interpolatedSearchPattern.map { it.isNotEmpty() }
    private val _filter =
        savedStateHandle.getStateFlow("filter", TransactionFilterModeEnum.None.name)
    val filter = _filter
        .map { TransactionFilterModeEnum.valueOf(it) }

    private val commonParameters = combine(
        _accountIdFlow.map { it.toUUID() }.filter { it.isNotEmpty() },
        _interpolatedSearchPattern,
        filter
    ) { accountId, pattern, filter ->
        val filters = ArrayList<TransactionFilter>()
        if (filter != TransactionFilterModeEnum.None)
            filters.add(TransactionFilter.TransactionTypeFilter(filter))

        if (pattern.isNotBlank()) {
            val ftsQuery = buildFtsQuery(pattern)
            if (ftsQuery != null) filters.add(TransactionFilter.TextFilter(ftsQuery))

            val dateFormat = LocalDate.Format { byUnicodePattern(platform.shortDateFormat) }
            dateFormat.parseOrNull(pattern)?.let { date ->
                filters.add(TransactionFilter.DateFilter(date.atTime(0, 0)))
            }

            pattern.toDoubleOrNull()?.let { doubleValue ->
                val amount = BigDecimal.fromDouble(doubleValue).abs()
                filters.add(
                    TransactionFilter.AmountFilter(
                        amount * BigDecimal.fromDouble(0.95),
                        amount * BigDecimal.fromDouble(1.05)
                    )
                )
            }
        }

        accountId to filters
    }

    private val commonParametersWithFormat = combine(
        commonParameters,
        transactionPrefsAccessor.preserveDecimalsFlow
    ) { params, preserveDecimals ->
        val formatFunction: (Currency, BigDecimal) -> String =
            { currency: Currency, amount: BigDecimal ->
                amount.formatWith(
                    platform,
                    currency,
                    preserveDecimals
                )
            }
        Triple(
            params.first,
            params.second,
            formatFunction
        )
    }

    val transactions: Flow<PagingData<AccountTransactionUiModel>> = commonParametersWithFormat
        .combine(_forceTransactionsUpdate) { source, _ -> source }
        .flatMapLatest {
            val config = PagingConfig(
                enablePlaceholders = true,
                pageSize = 100
            )
            Pager(
                config,
                pagingSourceFactory = { database.transactionDao.getForAccount(it.first, it.second) }
            ).flow.map { x -> Triple(x, it.second.isEmpty(), it.third) }
        }
        .map { (pagingData, hasNoFilter, formatFunction) ->
            val dateFormat =
                transactionPrefsAccessor.dateFormatFlow.first().let { fmt ->
                    LocalDateTime.Format { byUnicodePattern(fmt) }
                }
            val timeFormat =
                LocalDateTime.Format { byUnicodePattern(transactionPrefsAccessor.timeFormat) }
            val dateProvider: ((LocalDateTime) -> String) = { it.format(dateFormat) }
            val timeProvider: ((LocalDateTime) -> String) =
                if (transactionPrefsAccessor.showTimeFlow.first())
                    { date -> date.format(timeFormat) }
                else
                    { _ -> "" }
            val currentYear = currentLocalDateTime().year
            val yearProvider: ((LocalDateTime) -> Int?) = {
                val yearValue = it.year
                if (yearValue != currentYear)
                    yearValue
                else
                    null
            }

            val fields = transactionPrefsAccessor.transactionTemplateFieldsFlow.first()
            val hasReceiverField = fields.contains(TransactionTemplateFields.Receiver)
            val hasProjectField = fields.contains(TransactionTemplateFields.Project)
            val hasMemoField = fields.contains(TransactionTemplateFields.Memo)
            val hasTagsField = fields.contains(TransactionTemplateFields.Tags)

            val accountData = _accountFlow.first()
            var balance = accountData.first.balance ?: BigDecimal.zero()
            val groupTransactions = transactionPrefsAccessor.groupTransactionsFlow.first()
            val preserveDecimals = transactionPrefsAccessor.preserveDecimalsFlow.first()

            return@map if (groupTransactions)
                pagingData.map {
                    val model = AccountTransactionUiModel.DataUiModel.from(
                        platform,
                        preserveDecimals,
                        it,
                        yearProvider,
                        dateProvider,
                        timeProvider,
                        balance = if (hasNoFilter) AccountBalance(
                            balance,
                            formatFunction(it.currency, balance)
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
                        if (after != null && before?.date?.value?.date != after.date.value.date)
                            AccountTransactionUiModel.SeparatorUiModel(after.date.value.date.toString())
                        else
                            null
                    }
            else
                pagingData.map {
                    val model = AccountTransactionUiModel.DataUiModel.from(
                        platform,
                        preserveDecimals,
                        it,
                        yearProvider,
                        dateProvider,
                        timeProvider,
                        balance = if (hasNoFilter) AccountBalance(
                            balance,
                            formatFunction(it.currency, balance)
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
        _accountFlow.map { (_, currency) -> currency },
        database.currencyRepo.mainCurrency,
        _selectedIds.map { list -> list.map { it.toUUID() } },
        transactionPrefsAccessor.preserveDecimalsFlow
    ) { currency, mainCurrency, ids, preserveDecimals ->
        val amountInMainCurrency = database.transactionDao.sumTransactions(ids)
        return@combine if (currency.id != mainCurrency.id) {
            val amountInAccountsCurrency =
                database.transactionDao.sumAccountTransactions(ids)
            val balanceInMain = amountInMainCurrency.formatWith(
                platform,
                mainCurrency,
                preserveDecimals
            )
            val balanceInAccount = amountInAccountsCurrency.formatWith(
                platform,
                currency,
                preserveDecimals
            )
            "$balanceInMain [$balanceInAccount]"
        } else {
            amountInMainCurrency.formatWith(platform, mainCurrency, preserveDecimals)
        }
    }

    val filterPanelText = combine(
        commonParameters.combine(_forceTransactionsUpdate) { source, _ -> source },
        transactionPrefsAccessor.preserveDecimalsFlow
    ) { params, preserveDecimals -> Triple(params.first, params.second, preserveDecimals) }
        .flatMapLatest { (accountId, filters, preserveDecimals) ->
            if (filters.isEmpty())
                flowOf("" to 0)
            else {
                combine(
                    database.currencyRepo.mainCurrency,
                    with(sumForAccountErrorHandler) {
                        database.transactionDao.getSumForAccount(
                            accountId,
                            filters
                        ).catchSearchErrors(BigDecimal.zero())
                    },
                    with(countForAccountErrorHandler) {
                        database.transactionDao.getCountForAccount(
                            accountId,
                            filters
                        ).catchSearchErrors(0)
                    }
                ) { mainCurrency, amount, count ->
                    amount.formatWith(platform, mainCurrency, preserveDecimals) to count
                }
            }
        }

    fun setSearchPattern(value: String) {
        savedStateHandle["search"] = value
    }

    fun setFilter(value: TransactionFilterModeEnum) {
        savedStateHandle["filter"] = value.name
    }

    fun clearFilter() {
        setFilter(TransactionFilterModeEnum.None)
    }

    fun resetFilterAndSearch() {
        setSearchPattern("")
        clearFilter()
    }

    fun clearSelectedIds() {
        savedStateHandle["selected_ids"] = emptyList<String>()
    }

    val selectionMode = _selectedIds.map { it.isNotEmpty() }
    val selectedIds = _selectedIds
        .map { getSelectedIds(it) }

    fun triggerSelected(id: Uuid) {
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
        get() = TransactionFilterModeEnum.valueOf(_filter.value).isNotNone
    val hasFilterFlow = filter.map { it.isNotNone }

    val transactionOperations = applicationPrefsAccessor.transactionOperationsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, TransactionOperations.DefaultSet)

    fun maskSelectedAsConfirmed() = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getConfirmTransactionsUseCase()(getSelectedIds(_selectedIds.value))
        clearSelectedIds()
    }

    private fun getSelectedIds(value: List<String>) = value.map { it.toUUID() }

    fun deleteSelected() = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getDeleteTransactionsUseCase()(getSelectedIds(_selectedIds.value))
        widgetHelper.updateAllWidgets()
        clearSelectedIds()
    }

    fun clearReceiverForSelected() = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getChangeReceiverUseCase()(null, getSelectedIds(_selectedIds.value))
        clearSelectedIds()
    }

    fun changeReceiverForSelected(receiverId: Uuid) = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getChangeReceiverUseCase()(receiverId, getSelectedIds(_selectedIds.value))
        clearSelectedIds()
    }

    fun changeCategoryForSelected(categoryId: Uuid) = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getChangeCategoryUseCase()(categoryId, getSelectedIds(_selectedIds.value))
        clearSelectedIds()
    }

    fun clearProjectForSelected() = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getChangeProjectUseCase()(null, getSelectedIds(_selectedIds.value))
        clearSelectedIds()
    }

    fun changeProjectForSelected(projectId: Uuid) = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getChangeProjectUseCase()(projectId, getSelectedIds(_selectedIds.value))
        clearSelectedIds()
    }

    fun clearTagsForSelected() = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getChangeTagsUseCase()(emptyList(), getSelectedIds(_selectedIds.value))
        clearSelectedIds()
    }

    fun changeTagsForSelected(tags: List<String>) = viewModelScope.launch(Dispatchers.IO) {
        useCasesFactory.getChangeTagsUseCase()(tags, getSelectedIds(_selectedIds.value))
        clearSelectedIds()
    }

    fun removeLocationForSelected() = viewModelScope.launch(Dispatchers.IO) {
        val hasChanged =
            useCasesFactory.getRemoveLocationUseCase()(getSelectedIds(_selectedIds.value))
        clearSelectedIds()
        if (hasChanged)
            _forceTransactionsUpdate.update { it + 1 }
    }

    fun deleteAccount(accountId: Uuid) =
        viewModelScope.launch {
            database.accountDao.getLive(accountId).firstOrNull()?.let { account ->
                database.accountDao.remove(account)
                database.accountDao.updateAccountsBalance()
                GlobalBus.post(DataChangeNotification("Account", account))
                backgroundWorkerHelper.runDatabaseMaintenance()
                //Clearing "Review" data
                dashboardStorage.reset()
                widgetHelper.updateAllWidgets()
            }
        }

    fun matchBalanceTo(account: Account, value: BigDecimal, memo: String) =
        viewModelScope.launch(Dispatchers.IO) {
            account.balance = account.balance!!.add(value)
            database.accountDao.update(account)
            val transaction = Transaction(
                id = Uuid.new(),
                amount = value,
                accountId = account.id,
                isConfirmed = true,
                date = currentLocalDateTime(),
                memo = memo
            )
            database.transactionDao.add(transaction)
            viewModelScope.launch(Dispatchers.IO) {
                widgetHelper.updateAllWidgets()
            }
            GlobalBus.post(DataChangeNotification("Transaction", transaction))
            val newTransactionNotification = ModelFactory.toNotification(database, transaction)
            GlobalBus.post(TransactionNotificationPair(null, newTransactionNotification))
        }

    fun getInterestInfo(accountId: Uuid, onResult: (AccountInterestParameters) -> Unit) =
        viewModelScope.launch(Dispatchers.IO) {
            onResult(getAccountInterestInfoUseCase(accountId))
        }

    init {
        viewModelScope.launch {
            EventsReceiver().subscribe<SqlTableNotification> { event ->
                if (event.tableName == "Transaction") {
                    _forceTransactionsUpdate.update { it + 1 }
                } else if (event.tableName == "Account") {
                    _forceAccountUpdate.update { it + 1 }
                }
            }
        }
    }
}
