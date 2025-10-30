package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SqlTableNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.math.max
import kotlin.math.min
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class AccountListViewModel(
    private val database: IMoneyWalletDatabase,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage,
    private val accountUiModelFactory: AccountUiModelFactory,
    private val widgetHelper: WidgetHelper,
    private val backgroundWorkerHelper: BackgroundWorkerHelper,
) : ViewModel() {
    private val _tableNotification = MutableStateFlow(0)
    private val triggerFlow = merge(flowOf(1), _tableNotification)
    private val sourceAccountsFlow =
        triggerFlow.flatMapLatest { database.accountRepo.allWithBalanceNoCache }

    private val accountsFlow = combine(
        sourceAccountsFlow.map { it.toMutableList() },
        appPreferenceAccessor.accountsOrderFlow,
        appPreferenceAccessor.showClosedAccountsFlow
    ) { accounts, order, showClosed ->
        Log.d("AccountListViewModel", "viewmodel: New list of accounts from repo")
        if (order.isNotEmpty()) {
            for ((index, id) in order.withIndex()) {
                accounts.find { it.id == id }?.let {
                    val newIndex = max(0, min(index, accounts.size - 1))
                    accounts.remove(it)
                    accounts.add(newIndex, it)
                }
            }
        }
        accounts.filter { showClosed || it.isOpen }
    }

    val accounts = combine(
        accountsFlow,
        transactionPreferenceAccessor.preserveDecimalsFlow.flatMapLatest { preserveDecimals ->
            database.currencyRepo.observeAll.map { list ->
                list
                    .onEach { it.setPreserveDecimals(preserveDecimals) }
                    .associateBy { it.id }
            }
        }
    ) { accounts, currencies ->
        accounts
            .map {
                accountUiModelFactory.create(it, currencies[it.currencyId] ?: Currency.UNKNOWN)
            }
            .toImmutableList()
    }
        .shareIn(viewModelScope, SharingStarted.Lazily, 1)

    val showClosedAccounts = appPreferenceAccessor.showClosedAccountsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    val showAccounts = appPreferenceAccessor.showAccountGroupsFlow
        .map { !it }
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setAccountId(value: Uuid) = viewModelScope.launch(Dispatchers.IO) {
        appPreferenceAccessor.setLastUsedAccountId(value)
    }

    fun setViewGroups(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        appPreferenceAccessor.setShowAccountGroups(value)
    }

    fun setAccountsOrder(value: List<Uuid>) = viewModelScope.launch(Dispatchers.IO) {
        appPreferenceAccessor.setAccountsOrder(value)
    }

    fun setShowClosedAccounts(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        appPreferenceAccessor.setShowClosedAccounts(value)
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
