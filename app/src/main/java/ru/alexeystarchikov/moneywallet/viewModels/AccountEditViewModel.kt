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
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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

    fun setId(value: UUID) = _accountIdFlow.update { value }

    val isNewAccount = _accountIdFlow.map { it.isEmpty() }
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    var name by savedStateHandle.saveable { mutableStateOf("") }
    val type = savedStateHandle.getStateFlow("type", AccountType.Cash)
    var isOpen by savedStateHandle.saveable { mutableStateOf(true) }
    var considerBalance by savedStateHandle.saveable { mutableStateOf(true) }
    var description by savedStateHandle.saveable { mutableStateOf("") }
    val image = savedStateHandle.getStateFlow<ByteArray?>("image", null)
    var balance = savedStateHandle.getStateFlow("balance", BigDecimal.ZERO)

    val currencies = database.currencyRepo.observeAll
        .map { list ->
            list.map { CurrencyUiModel(it.id, it.name, it.isoCode, it.suffix ?: "") }
                .toImmutableList()
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())
    var currency by savedStateHandle.saveable {
        mutableStateOf(
            CurrencyUiModel(
                UUID.randomUUID(),
                "",
                "",
                ""
            )
        )
    }


    private var accountId = emptyGuid()
    private var initialBalance: BigDecimal? = null
    private var additionalInfo: String? = null
    private val _editModeFlow = MutableStateFlow(false)
    private val _currencyFlow = MutableStateFlow<Currency?>(null)
    private val _additionalInfoFlow = MutableSharedFlow<String?>(1)

    fun editMode() = _editModeFlow.asStateFlow()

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
            _accountIdFlow.filter { it.isNotEmpty() }.collect {
                database.accountDao.getWithCurrency(it)?.let { account ->
                    name = account.account.name
                    setType(account.account.type)
                    isOpen = account.account.isOpen
                    considerBalance = account.account.isConsiderBalance
                    description = account.account.description ?: ""
                    setImage(account.account.image)
                    currency = CurrencyUiModel(
                        account.currency.id,
                        account.currency.name,
                        account.currency.isoCode,
                        account.currency.suffix ?: ""
                    )
                }
            }
        }
        viewModelScope.launch {
            _accountIdFlow.filter { it.isEmpty() }
                .flatMapLatest { database.currencyRepo.mainCurrency }
                .collect {
                    currency = CurrencyUiModel(
                        it.id,
                        it.name,
                        it.isoCode,
                        it.suffix ?: ""
                    )
                }
        }
    }
}
