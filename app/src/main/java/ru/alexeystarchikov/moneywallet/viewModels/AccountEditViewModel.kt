package ru.alexeystarchikov.moneywallet.viewModels

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.domain.CurrencyUiModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject

@OptIn(SavedStateHandleSaveableApi::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class AccountEditViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val _accountIdFlow = MutableStateFlow(emptyGuid())
    private val _balance = savedStateHandle.getStateFlow("balance", BigDecimal.ZERO)
    private val _currency = savedStateHandle.getStateFlow("currencyId", emptyGuid())
        .flatMapLatest { id ->
            if (id.isEmpty())
                database.currencyRepo.mainCurrency
            else
                database.currencyRepo.observeAll.map { l -> l.first { it.id == id } }
        }
        .onEach { it.setPreserveDecimals(preferenceAccessor.preserveDecimals) }

    fun setId(value: UUID) = _accountIdFlow.update { value }

    val isNewAccount = _accountIdFlow.map { it.isEmpty() }
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    var name by savedStateHandle.saveable { mutableStateOf("") }
    val type = savedStateHandle.getStateFlow("type", AccountType.Cash)
    var isOpen by savedStateHandle.saveable { mutableStateOf(true) }
    var considerBalance by savedStateHandle.saveable { mutableStateOf(true) }
    var description by savedStateHandle.saveable { mutableStateOf("") }
    val image = savedStateHandle.getStateFlow<ByteArray?>("image", null)

    val balanceText = combine(
        _accountIdFlow,
        _currency,
        _balance
    ) { id, currency, balance ->
        if (id.isNotEmpty())
            ""
        else
            currency.amountToText(balance)
    }.stateIn(viewModelScope, SharingStarted.Lazily, "")

    val currencies = database.currencyRepo.observeAll
        .map { list ->
            list.map { CurrencyUiModel(it.id, it.name, it.isoCode, it.suffix ?: "", 2) }
                .toImmutableList()
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    val currency = _currency
        .map { CurrencyUiModel(it.id, it.name, it.isoCode, it.suffix ?: "", 2) }
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            CurrencyUiModel(UUID.randomUUID(), "", "", "", 2)
        )

    fun setCurrency(value: CurrencyUiModel) {
        savedStateHandle["currencyId"] = value.id
    }

    fun setBalance(value: BigDecimal) {
        savedStateHandle["balance"] = value
    }

    fun getBalanceValue(): BigDecimal = _balance.value


    private var additionalInfo: String? = null
    private val _additionalInfoFlow = MutableSharedFlow<String?>(1)

    fun setType(value: AccountType) {
        if (savedStateHandle.get<AccountType>("type") != value) {
            savedStateHandle["type"] = value
            if (!additionalInfo.isNullOrBlank()) {
                additionalInfo = null
                viewModelScope.launch {
                    _additionalInfoFlow.emit(additionalInfo)
                }
            }
        }
    }

    fun setAdditionalInfo(value: String?) {
        if (additionalInfo != value) {
            additionalInfo = value
            viewModelScope.launch {
                _additionalInfoFlow.emit(additionalInfo)
            }
        }
    }

    fun <T> getAdditionalValue(name: String?, defaultValue: T): T {
        return AccountHelper.getValue(additionalInfo, name, defaultValue)
    }

    fun <T> setAdditionalValue(name: String?, value: T) {
        val info = AccountHelper.setValue(additionalInfo, name, value)
        if (info != additionalInfo) {
            additionalInfo = info
            viewModelScope.launch {
                _additionalInfoFlow.emit(additionalInfo)
            }
        }
    }

    fun setImage(value: ByteArray?) {
        savedStateHandle["image"] = value
    }

    fun save(context: Context): AccountWithCurrency {
        val accountId = _accountIdFlow.value
        val accountModel = if (accountId.isNotEmpty()) database.accountDao[accountId] else Account()
        accountModel!!.name = name
        accountModel.type = type.value
        accountModel.isOpen = isOpen
        accountModel.isConsiderBalance = considerBalance
        accountModel.description = if (description.isNotBlank()) description.trim() else null
        accountModel.additionalInfo = additionalInfo
        accountModel.currencyId = currency.value.id
        accountModel.image = image.value
        if (accountId.isNotEmpty()) {
            val needResetDashboard =
                database.accountDao[accountId]!!.isConsiderBalance != accountModel.isConsiderBalance
            database.accountDao.update(accountModel)
            if (needResetDashboard)
                viewModelScope.launch {
                    dashboardStorage.reset()
                }
        } else {
            database.accountDao.add(accountModel)
            if (getBalanceValue().abs() > BigDecimal(1e-6)) {
                val transaction = Transaction()
                transaction.amount = getBalanceValue()
                transaction.accountId = accountModel.id
                transaction.isConfirmed = true
                transaction.memo =
                    context.getString(R.string.account_edit_initial_balance_transaction_memo)
                database.transactionDao.add(transaction)
                val newTransactionNotification = ModelFactory.toNotification(database, transaction)
                GlobalBus.post(TransactionNotificationPair(null, newTransactionNotification))
            }
        }
        GlobalBus.post(DataChangeNotification("Account", accountModel))

        return AccountWithCurrency().apply {
            account = accountModel
            currency = database.currencyRepo.get(this@AccountEditViewModel.currency.value.id)!!
        }
    }

    init {
        viewModelScope.launch {
            _accountIdFlow.filter { it.isNotEmpty() }.collect {
                database.accountDao.getWithCurrency(it)?.let { account ->
                    name = account.account.name
                    setType(account.account.type)
                    isOpen = account.account.isOpen
                    considerBalance = account.account.isConsiderBalance
                    description = account.account.description ?: ""
                    setImage(account.account.image)
                    savedStateHandle["currencyId"] = account.currency.id
                }
            }
        }
    }
}
