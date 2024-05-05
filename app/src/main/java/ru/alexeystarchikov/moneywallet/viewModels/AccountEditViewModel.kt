package ru.alexeystarchikov.moneywallet.viewModels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

@HiltViewModel
class AccountEditViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage
) : ViewModel() {
    private val _accountIdFlow = MutableStateFlow(emptyGuid())

    fun setId(value: UUID) = _accountIdFlow.update { value }

    val isNewAccount = _accountIdFlow.map { it.isEmpty() }
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    val currencies = database.currencyRepo.observeAll
        .map { list ->
            list.map { CurrencyUiModel(it.id, it.name, it.isoCode, it.suffix ?: "") }
                .toImmutableList()
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())




    private var accountId = emptyGuid()
    var currency: Currency? = null
        private set
    var name: String? = null
        private set
    var type: AccountType = AccountType.Cash
        private set
    private var initialBalance: BigDecimal? = null
    private var opened = false
    private var considered = false
    private var description: String? = null
    private var additionalInfo: String? = null
    var image: ByteArray? = null
        private set
    private val _editModeFlow = MutableStateFlow(false)
    private val _nameFlow = MutableStateFlow("")
    private val _currencyFlow = MutableStateFlow<Currency?>(null)
    private val _initialBalanceFlow = MutableStateFlow(BigDecimal.ZERO)
    private val _typeFlow = MutableStateFlow(type)
    private val _openedFlow = MutableStateFlow(true)
    private val _consideredFlow = MutableStateFlow(true)
    private val _descriptionFlow = MutableStateFlow<String?>(null)
    private val _additionalInfoFlow = MutableSharedFlow<String?>(1)
    private val _imageFlow = MutableStateFlow<ByteArray?>(null)

    suspend fun init(accountId: UUID, accountType: AccountType) {
        this.accountId = accountId
        initialBalance = BigDecimal.ZERO
        if (accountId.isNotEmpty()) {
            val account = database.accountDao[accountId]
            currency = database.currencyRepo.getForAccount(accountId) ?: Currency.UNKNOWN
            name = account!!.name
            type = account.type
            opened = account.isOpen
            considered = account.isConsiderBalance
            description = account.description
            additionalInfo = account.additionalInfo
            image = account.image
        } else {
            currency = database.currencyRepo.mainCurrency.first()
            if (currency == null) {
                throw Exception("No currency")
//                val currencies = database.currencyDao.all
//                if (currencies.isNotEmpty()) {
//                    currency = currencies[0]
//                }
            }
            if (currency == null) {
                //No currencies, creating new one
                database.currencyDao.add(
                    Currency(
                        "US Dollar",
                        "$",
                        2,
                        "USD",
                        prefix = true,
                        main = true
                    )
                )
                currency = database.currencyRepo.mainCurrency.first()
            }
            name = ""
            type = accountType
            opened = true
            considered = true
            description = null
            additionalInfo = null
            image = null
        }
        currency!!.setPreserveDecimals(preferenceAccessor.preserveDecimals)
        _editModeFlow.emit(accountId.isNotEmpty())
        _nameFlow.emit(name!!)
        _currencyFlow.emit(currency)
        _typeFlow.emit(type)
        _initialBalanceFlow.emit(initialBalance)
        _openedFlow.emit(opened)
        _consideredFlow.emit(considered)
        _descriptionFlow.emit(description)
        _additionalInfoFlow.emit(additionalInfo)
        _imageFlow.emit(image)
    }

    fun editMode() = _editModeFlow.asStateFlow()
    fun name() = _nameFlow.asStateFlow()
    fun type() = _typeFlow.asStateFlow()
    fun initialBalanceText() =
        combine(_currencyFlow.filterNotNull(), _initialBalanceFlow) { currency, amount ->
            currency.amountToText(amount)
        }

    fun opened() = _openedFlow.asStateFlow()
    fun considered() = _consideredFlow.asStateFlow()
    fun description() = _descriptionFlow.asStateFlow()
    fun additionalInfo() = _additionalInfoFlow.asSharedFlow()
    fun image() = _imageFlow.asStateFlow()
    fun allCurrencies() = database.currencyRepo.observeAll
    fun currency() = _currencyFlow.asStateFlow()

    fun getInitialBalance(): BigDecimal? {
        return initialBalance
    }

    fun setName(value: String) {
        if (name != value) {
            name = value
            _nameFlow.update { value }
        }
    }

    fun setType(value: AccountType) {
        if (type != value) {
            type = value
            _typeFlow.update { value }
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

    fun setOpened(value: Boolean) {
        if (opened != value) {
            opened = value
            _openedFlow.update { value }
        }
    }

    fun setConsidered(value: Boolean) {
        if (considered != value) {
            considered = value
            _consideredFlow.update { value }
        }
    }

    fun setDescription(value: String?) {
        if (description != value) {
            description = value
            _descriptionFlow.update { value }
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
        if (image != value) {
            image = value
            _imageFlow.update { value }
        }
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
        account!!.name = name!!
        account.type = type
        account.isOpen = opened
        account.isConsiderBalance = considered
        account.description = description
        account.additionalInfo = additionalInfo
        account.currencyId = currency!!.id
        account.image = image
        if (accountId.isNotEmpty()) {
            val needResetDashboard =
                database.accountDao[accountId]!!.isConsiderBalance != account.isConsiderBalance
            database.accountDao.update(account)
            if (needResetDashboard)
                viewModelScope.launch {
                    dashboardStorage.reset()
                }
        } else {
            database.accountDao.add(account)
            if (initialBalance!!.compareTo(BigDecimal.ZERO) != 0) {
                val transaction = Transaction()
                transaction.amount = initialBalance!!
                transaction.accountId = account.id
                transaction.isConfirmed = true
                transaction.memo =
                    context.getString(R.string.account_edit_initial_balance_transaction_memo)
                database.transactionDao.add(transaction)
                val newTransactionNotification = toNotification(database, transaction)
                GlobalBus.post(TransactionNotificationPair(null, newTransactionNotification))
            }
        }
        GlobalBus.post(DataChangeNotification("Account", account))

        return account
    }
}
