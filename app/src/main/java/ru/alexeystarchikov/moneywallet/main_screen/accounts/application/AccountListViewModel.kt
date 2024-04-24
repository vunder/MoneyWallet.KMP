package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CurrencyWithRate
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCaseFactory
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AccountListViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: PreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage,
    private val accountDetailsFactory: AccountDetailsUseCaseFactory
) : ViewModel() {
    private val _notificationsFlow = MutableSharedFlow<String>()
    private val _triggerFlow = merge(flowOf("Account"), _notificationsFlow)
        .filter { it == "Account" }

    fun notify(name: String) {
        viewModelScope.launch {
            _notificationsFlow.emit(name)
        }
    }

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
            accounts
                .map {
                    val hasProjection = database.accountDao.hasProjection(it.account.id).first()
                    val useCase = accountDetailsFactory.get(it.account.type)
                    val details = useCase(it.account, it.currency)
                    when (it.account.type) {
                        AccountType.CreditCard -> {
                            val creditLimit = AccountHelper.getValue(
                                it.account.additionalInfo,
                                Account.CREDIT_LIMIT_INFO,
                                BigDecimal.ZERO
                            )
                            val available =
                                (it.account.balance ?: BigDecimal.ZERO).subtract(creditLimit)

                            AccountUiModel.CreditCardAccountUiModel(
                                id = it.account.id,
                                name = it.account.name,
                                image = it.account.image,
                                balance = AccountBalance(
                                    it.account.balance ?: BigDecimal.ZERO,
                                    it.currency.amountToText(it.account.balance)
                                ),
                                available = if (creditLimit != BigDecimal.ZERO)
                                    AccountBalance(creditLimit, it.currency.amountToText(available))
                                else
                                    AccountBalance.ZERO,
                                creditUsage = if (creditLimit != BigDecimal.ZERO)
                                    available.divide(creditLimit).abs().toFloat()
                                else
                                    null,
                                isOpen = it.account.isOpen,
                                hasProjection = hasProjection,
                                currencyCode = it.currency.isoCode,
                                details = details
                            )
                        }

                        AccountType.DebitCard -> {
                            val overdraft = AccountHelper.getValue(
                                it.account.additionalInfo,
                                Account.OVERDRAFT_INFO,
                                BigDecimal.ZERO
                            )
                            val balance = it.account.balance ?: BigDecimal.ZERO
                            AccountUiModel.DebitCardAccountUiModel(
                                id = it.account.id,
                                name = it.account.name,
                                image = it.account.image,
                                balance = AccountBalance(
                                    balance,
                                    it.currency.amountToText(it.account.balance)
                                ),
                                available = if (overdraft != BigDecimal.ZERO)
                                    AccountBalance(
                                        balance.add(overdraft),
                                        it.currency.amountToText(balance.add(overdraft))
                                    )
                                else
                                    AccountBalance.ZERO,
                                isOpen = it.account.isOpen,
                                hasProjection = hasProjection,
                                currencyCode = it.currency.isoCode,
                                details = details
                            )
                        }

                        AccountType.Loan -> AccountUiModel.LoanAccountUiModel(
                            id = it.account.id,
                            name = it.account.name,
                            image = it.account.image,
                            balance = AccountBalance(
                                it.account.balance ?: BigDecimal.ZERO,
                                it.currency.amountToText(it.account.balance)
                            ),
                            isOpen = it.account.isOpen,
                            hasProjection = hasProjection,
                            currencyCode = it.currency.isoCode,
                            details = details
                        )

                        else -> AccountUiModel.GenericAccountUiModel(
                            id = it.account.id,
                            name = it.account.name,
                            type = it.account.type,
                            image = it.account.image,
                            balance = AccountBalance(
                                it.account.balance ?: BigDecimal.ZERO,
                                it.currency.amountToText(it.account.balance)
                            ),
                            isOpen = it.account.isOpen,
                            hasProjection = hasProjection,
                            currencyCode = it.currency.isoCode,
                            details = details
                        )
                    }
                }
                .toImmutableList()
        }

    val accountGroups
        get() = combine(
            preferenceAccessor.showAccountGroupsFlow.filter { it }
                .flatMapLatest { database.accountRepo.groupsWithDetails },
            database.currencyDao.observeAll(),
            database.currencyRateDao.latestRates()
        ) { groups, currencies, rates ->
            val currenciesWithDetails = currencies.map {
                CurrencyWithRate().apply {
                    currency = it
                    rate = rates.firstOrNull { rate -> rate.parentCurrencyId == it.id }
                }
            }

            Pair(groups, currenciesWithDetails)
        }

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
                database.accountDao.remove(account)
                GlobalBus.post(DataChangeNotification("Account", account))
                DatabaseMaintenanceWorker.runManually(context)
                //Clearing "Review" data
                dashboardStorage.reset()
                WidgetHelper.updateAllWidgets(context)
            }
        }

    init {
        EventsReceiver()
            .subscribe<SyncNotification> {
                notify(it.tableName)
                database.notifyTableChange(it.tableName)
            }
    }
}
