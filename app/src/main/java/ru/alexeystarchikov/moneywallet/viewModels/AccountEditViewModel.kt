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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.domain.CurrencyUiModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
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
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory.toNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject

@OptIn(SavedStateHandleSaveableApi::class)
@HiltViewModel
class AccountEditViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val _accountIdFlow = MutableStateFlow(emptyGuid())
    private val _accountFlow = _accountIdFlow
        .flatMapLatest { database.accountRepo.allWithCurrencyAndBalance }

    fun setId(value: UUID) = _accountIdFlow.update { value }

    val isNewAccount = _accountIdFlow.map { it.isEmpty() }
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    var name by savedStateHandle.saveable { mutableStateOf("") }
    val type = savedStateHandle.getStateFlow("type", AccountType.Cash)
    var isOpen by savedStateHandle.saveable { mutableStateOf(true) }
    var considerBalance by savedStateHandle.saveable { mutableStateOf(true) }
    var description by savedStateHandle.saveable { mutableStateOf("") }
    val image = savedStateHandle.getStateFlow<ByteArray?>("image", null)

    val currencies = database.currencyRepo.observeAll
        .map { list ->
            list.map { CurrencyUiModel(it.id, it.name, it.isoCode, it.suffix ?: "") }
                .toImmutableList()
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())


    private var accountId = emptyGuid()
    var currency: Currency? = null
        private set
    private var initialBalance: BigDecimal? = null
    private var additionalInfo: String? = null
    private val _editModeFlow = MutableStateFlow(false)
    private val _nameFlow = MutableStateFlow("")
    private val _currencyFlow = MutableStateFlow<Currency?>(null)
    private val _initialBalanceFlow = MutableStateFlow(BigDecimal.ZERO)
    private val _additionalInfoFlow = MutableSharedFlow<String?>(1)
    private val _imageFlow = MutableStateFlow<ByteArray?>(null)

    fun editMode() = _editModeFlow.asStateFlow()
    fun initialBalanceText() =
        combine(_currencyFlow.filterNotNull(), _initialBalanceFlow) { currency, amount ->
            currency.amountToText(amount)
        }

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

    fun setInitialBalance(value: BigDecimal) {
        if (initialBalance!!.subtract(value).abs().toDouble() > 1e-6) {
            initialBalance = value
            _initialBalanceFlow.update { value }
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

    fun setCurrency(value: Currency) {
        if (currency != value) {
            currency = value
            currency!!.setPreserveDecimals(preferenceAccessor.preserveDecimals)
            _currencyFlow.update { currency!! }
            viewModelScope.launch {
                _additionalInfoFlow.emit(additionalInfo)
            }
        }
    }

    fun save(context: Context): Account {
        val account = if (accountId.isNotEmpty()) database.accountDao[accountId] else Account()
//        account!!.name = name!!
//        account.type = type
//        account.isOpen = opened
//        account.isConsiderBalance = considered
//        account.description = description
//        account.additionalInfo = additionalInfo
//        account.currencyId = currency!!.id
//        account.image = image
//        if (accountId.isNotEmpty()) {
//            val needResetDashboard =
//                database.accountDao[accountId]!!.isConsiderBalance != account.isConsiderBalance
//            database.accountDao.update(account)
//            if (needResetDashboard)
//                viewModelScope.launch {
//                    dashboardStorage.reset()
//                }
//        } else {
//            database.accountDao.add(account)
//            if (initialBalance!!.compareTo(BigDecimal.ZERO) != 0) {
//                val transaction = Transaction()
//                transaction.amount = initialBalance!!
//                transaction.accountId = account.id
//                transaction.isConfirmed = true
//                transaction.memo =
//                    context.getString(R.string.account_edit_initial_balance_transaction_memo)
//                database.transactionDao.add(transaction)
//                val newTransactionNotification = toNotification(database, transaction)
//                GlobalBus.post(TransactionNotificationPair(null, newTransactionNotification))
//            }
//        }
//        GlobalBus.post(DataChangeNotification("Account", account))

        return account!!
    }

    init {
        viewModelScope.launch {
            _accountIdFlow.collect {
                database.accountDao.get(it)?.let { account ->
                    name = account.name
                    setType(account.type)
                    isOpen = account.isOpen
                    considerBalance = account.isConsiderBalance
                    description = account.description ?: ""
                    setImage(account.image)
                }
            }
        }
    }
}
