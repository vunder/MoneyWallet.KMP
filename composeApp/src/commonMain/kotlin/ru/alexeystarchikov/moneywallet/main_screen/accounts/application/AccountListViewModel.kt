package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountsSummary
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountsSummaryUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountsTabUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.MainCurrencyConverter
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.orderedBy
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SqlTableNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@Immutable
@OptIn(ExperimentalCoroutinesApi::class)
class AccountListViewModel(
    private val database: IMoneyWalletDatabase,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage,
    private val accountUiModelFactory: AccountUiModelFactory,
    private val widgetHelper: WidgetHelper,
    private val backgroundWorkerHelper: BackgroundWorkerHelper,
    private val platform: Platform,
    transactionPreferences: TransactionPreferenceAccessor,
) : ViewModel() {
    private val _tableNotification = MutableStateFlow(0)
    private val triggerFlow = merge(flowOf(1), _tableNotification)
    private val sourceAccountsFlow =
        triggerFlow.flatMapLatest { database.accountRepo.allWithBalanceNoCache }

    // No distinctUntilChanged: Account.equals ignores isOpen, isConsiderBalance and other shown fields
    private val orderedAccountsFlow = combine(
        sourceAccountsFlow,
        appPreferenceAccessor.accountsOrderFlow
    ) { accounts, order ->
        Log.d("AccountListViewModel", "viewmodel: New list of accounts from repo")
        accounts.orderedBy(order)
    }

    /** Accounts for the account pickers */
    val accounts = combine(
        orderedAccountsFlow,
        appPreferenceAccessor.showClosedAccountsFlow,
        database.currencyRepo.observeAll.map { list -> list.associateBy { it.id } }
    ) { accounts, showClosed, currencies ->
        accounts
            .filter { showClosed || it.isOpen }
            .map {
                accountUiModelFactory.create(it, currencies[it.currencyId] ?: Currency.UNKNOWN)
            }
            .toImmutableList()
    }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    val showClosedAccounts = appPreferenceAccessor.showClosedAccountsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    /** The accounts tab in the user's order; closed accounts are separate unless they are shown with the others */
    val tab = combine(
        orderedAccountsFlow,
        database.currencyRepo.observeAll,
        database.currencyRateDao.actualRates(),
        transactionPreferences.preserveDecimalsFlow,
        appPreferenceAccessor.showClosedAccountsFlow
    ) { accounts, currencies, rates, preserveDecimals, showClosed ->
        val currencyById = currencies.associateBy { it.id }
        val mainCurrency = currencies.firstOrNull { it.isMain } ?: Currency.UNKNOWN
        val converter = MainCurrencyConverter(mainCurrency, rates) {
            it.formatWith(platform, mainCurrency, preserveDecimals)
        }

        val (first, closed) = accounts
            .map {
                accountUiModelFactory.createRow(
                    account = it,
                    currency = currencyById[it.currencyId] ?: Currency.UNKNOWN,
                    converter = converter
                ) to (showClosed || it.isOpen)
            }
            .partition { (_, isFirst) -> isFirst }
        val summary = AccountsSummary.of(accounts, converter)
        AccountsTabUiModel(
            accounts = first.map { it.first }.toImmutableList(),
            closed = closed.map { it.first }.toImmutableList(),
            summary = AccountsSummaryUiModel(
                total = converter.toBalance(summary.total),
                have = converter.toBalance(summary.have),
                owe = converter.toBalance(summary.owe)
            )
        )
    }
        .stateIn(viewModelScope, SharingStarted.Lazily, AccountsTabUiModel())

    val showAccounts = appPreferenceAccessor.showAccountGroupsFlow
        .map { !it }
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setAccountId(value: Uuid) = viewModelScope.launch(Dispatchers.IO) {
        appPreferenceAccessor.setLastUsedAccountId(value)
    }

    fun setViewGroups(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        appPreferenceAccessor.setShowAccountGroups(value)
    }

    fun setShowClosedAccounts(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        appPreferenceAccessor.setShowClosedAccounts(value)
    }

    /** Saves the order of open accounts; closed ones go after them in their current order */
    fun setOpenAccountsOrder(value: List<Uuid>) = viewModelScope.launch(Dispatchers.IO) {
        val (open, closed) = orderedAccountsFlow.first().partition { it.isOpen }
        // An account opened or created meanwhile is not in the value
        val rest = (open + closed).map { it.id } - value.toSet()
        appPreferenceAccessor.setAccountsOrder(value + rest)
    }

    fun deleteAccount(accountId: Uuid) =
        viewModelScope.launch(Dispatchers.IO) {
            database.accountDao.getLive(accountId).firstOrNull()?.let { account ->
                database.accountDao.remove(account)
                database.accountDao.updateAccountsBalance()
                GlobalBus.post(DataChangeNotification("Account", account))
                backgroundWorkerHelper.runDatabaseMaintenance(true)
                //Clearing "Review" data
                dashboardStorage.reset()
                widgetHelper.updateAllWidgets()
            }
        }

    init {
        viewModelScope.launch {
            EventsReceiver().subscribe<SqlTableNotification> {
                if (it.tableName == "Account") {
                    _tableNotification.update { x -> x + 1 }
                }
            }
        }
    }
}
