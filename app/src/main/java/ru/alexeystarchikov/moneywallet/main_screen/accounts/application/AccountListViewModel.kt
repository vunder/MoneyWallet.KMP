package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import java.util.UUID
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AccountListViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: ApplicationPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage,
    private val accountUiModelFactory: AccountUiModelFactory
) : ViewModel() {
    private val _notificationsFlow = MutableSharedFlow<Int>()
    private val _triggerFlow = merge(flowOf(1), _notificationsFlow)

    private val accountsFlow = combine(
        _triggerFlow.flatMapLatest { database.accountRepo.allWithCurrencyAndBalance.map { it.toMutableList() } },
        preferenceAccessor.accountsOrderFlow,
        preferenceAccessor.showClosedAccountsFlow
    ) { accounts, order, showClosed ->
        Log.d("accounts list", "viewmodel: New list of accounts from repo")
        if (order.isNotEmpty()) {
            for ((index, id) in order.withIndex()) {
                accounts.find { it.account.id == id }?.let {
                    val newIndex = max(0, min(index, accounts.size - 1))
                    accounts.remove(it)
                    accounts.add(newIndex, it)
                }
            }
        }
        accounts.filter { showClosed || it.account.isOpen }
    }

    val accounts = accountsFlow
        .onEach {
            it
                .filter { account -> account.hasNoCurrency() }
                .forEach { account -> account.currency = Currency.UNKNOWN }
        }
        .map { accounts ->
            val preserveDecimals = preferenceAccessor.preserveDecimals
            accounts
                .map {
                    it.currency.setPreserveDecimals(preserveDecimals)
                    accountUiModelFactory.create(it.account, it.currency)
                }
                .toImmutableList()
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    val showClosedAccounts = preferenceAccessor.showClosedAccountsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.showClosedAccounts)

    val showAccounts = preferenceAccessor.showAccountGroupsFlow
        .map { !it }
        .stateIn(viewModelScope, SharingStarted.Lazily, !preferenceAccessor.showAccountGroups)

    fun setAccountId(value: UUID) {
        preferenceAccessor.lastUsedAccountId = value
    }

    fun setViewGroups(value: Boolean) {
        preferenceAccessor.showAccountGroups = value
    }

    fun setAccountsOrder(value: List<UUID>) {
        preferenceAccessor.accountsOrder = value
    }

    fun setShowClosedAccounts(value: Boolean) {
        preferenceAccessor.showClosedAccounts = value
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
                DatabaseMaintenanceWorker.runManually(context, false)
                //Clearing "Review" data
                dashboardStorage.reset()
                WidgetHelper.updateAllWidgets(context)
            }
        }

    init {
        EventsReceiver()
            .subscribe<SyncNotification> {
                if (it.tableName == "Account")
                    _notificationsFlow.emit(1)
            }
    }
}
