package ru.alexeystarchikov.moneywallet.accounts.application

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.domain.CurrencyUiModel
import ru.alexeystarchikov.moneywallet.accounts.domain.DateFormatUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.FormattedDate
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import ru.alexeystarchikov.moneywallet.toImmutableList
import java.math.BigDecimal
import java.util.Locale
import kotlin.math.abs
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(SavedStateHandleSaveableApi::class, ExperimentalCoroutinesApi::class,
    ExperimentalUuidApi::class
)
class AccountEditViewModel(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage,
    private val savedStateHandle: SavedStateHandle,
    private val dateFormatUseCase: DateFormatUseCase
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
        .flatMapLatest { currency ->
            preferenceAccessor.preserveDecimalsFlow.map {
                currency.setPreserveDecimals(it)
                currency
            }
        }
    private val _additionalInfo = savedStateHandle.getStateFlow<String?>("additional_info", null)

    fun setId(value: Uuid) = _accountIdFlow.update { value }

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
            CurrencyUiModel(Uuid.new(), "", "", "", 2)
        )

    fun setCurrency(value: CurrencyUiModel) {
        savedStateHandle["currencyId"] = value.id
    }

    fun setBalance(value: BigDecimal) {
        savedStateHandle["balance"] = value
    }

    fun getBalanceValue(): BigDecimal = _balance.value


    fun setType(value: AccountType) {
        if (savedStateHandle.get<AccountType>("type") != value) {
            savedStateHandle["type"] = value
            savedStateHandle["additional_info"] = null
        }
    }

    fun setImage(value: ByteArray?) {
        savedStateHandle["image"] = value
    }

    fun save(context: Context) = viewModelScope.launch(Dispatchers.IO+ SupervisorJob()) {
        val accountId = _accountIdFlow.value
        val accountModel = if (accountId.isNotEmpty()) database.accountDao.get(accountId) else Account()
        if (accountId.isNotEmpty()) {
            val oldRate =
                AccountHelper.getValue(accountModel?.additionalInfo, Account.INTEREST_RATE_INFO, .0)
            val newRate =
                AccountHelper.getValue(_additionalInfo.value, Account.INTEREST_RATE_INFO, .0)
            if (abs(oldRate - newRate) > 1e-6 && abs(newRate) < 1e-6) {
                database.scheduledTransactionDao.getAccountInterestSchedule(accountId)?.let {
                    if (it.isExecuteAutomatically) {
                        it.isExecuteAutomatically = false
                        database.scheduledTransactionDao.update(it)
                    }
                }
            }
        }
        accountModel!!.name = name
        accountModel.type = type.value
        accountModel.isOpen = isOpen
        accountModel.isConsiderBalance = considerBalance
        accountModel.description = if (description.isNotBlank()) description.trim() else null
        accountModel.additionalInfo = _additionalInfo.value
        accountModel.currencyId = currency.value.id
        accountModel.image = image.value
        if (accountId.isNotEmpty()) {
            val needResetDashboard =
                database.accountDao.get(accountId)!!.isConsiderBalance != accountModel.isConsiderBalance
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

//        onResult(accountModel)
    }

    // Bank account
    fun getInterestRateValue(): Double = this.getAdditionalValue(Account.INTEREST_RATE_INFO, 0.0)
    val interestRate = combine(
        _currency,
        _additionalInfo
    ) { currency, _ ->
        String.format(
            Locale.getDefault(),
            "%.${currency.digits}f%%",
            getInterestRateValue()
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, "")

    fun getIncomeTaxValue(): Double = this.getAdditionalValue(Account.INCOME_TAX, 0.0)
    val incomeTax = combine(
        _currency,
        _additionalInfo
    ) { currency, _ ->
        String.format(
            Locale.getDefault(),
            "%.${currency.digits}f%%",
            getIncomeTaxValue()
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, "")

    fun setInterestRateValue(value: Double) =
        this.setAdditionalValue(Account.INTEREST_RATE_INFO, value)

    fun setIncomeTaxValue(value: Double) =
        this.setAdditionalValue(Account.INCOME_TAX, value)

    // Credit card
    fun getCreditLimitValue(): BigDecimal =
        this.getAdditionalValue(Account.CREDIT_LIMIT_INFO, BigDecimal.ZERO)

    val creditLimit = combine(
        _currency,
        _additionalInfo
    ) { currency, _ ->
        currency.amountToText(getCreditLimitValue())
    }.stateIn(viewModelScope, SharingStarted.Lazily, "")

    fun setCreditLimitValue(value: BigDecimal) =
        this.setAdditionalValue(Account.CREDIT_LIMIT_INFO, value)

    val gracePeriod = _additionalInfo
        .map { getAdditionalValue(it, Account.GRACE_PERIOD, 1) }
        .stateIn(viewModelScope, SharingStarted.Lazily, 1)

    fun setGracePeriod(value: Int) = setAdditionalValue(Account.GRACE_PERIOD, value)

    val gracePeriodDay = _additionalInfo
        .map { getAdditionalValue(it, Account.GRACE_PERIOD_DAY, 1) }
        .stateIn(viewModelScope, SharingStarted.Lazily, 1)

    fun setGracePeriodDay(value: Int) = setAdditionalValue(Account.GRACE_PERIOD_DAY, value)

    // Debit Card
    fun getOverdraftValue(): BigDecimal =
        this.getAdditionalValue(Account.OVERDRAFT_INFO, BigDecimal.ZERO)

    val overdraft = combine(
        _currency,
        _additionalInfo
    ) { currency, _ ->
        currency.amountToText(getOverdraftValue())
    }.stateIn(viewModelScope, SharingStarted.Lazily, "")

    fun setOverdraftValue(value: BigDecimal) =
        this.setAdditionalValue(Account.OVERDRAFT_INFO, value)

    // Deposit
    val startDate = _additionalInfo
        .map {
            val date =
                getAdditionalValue(it, Account.SAVING_ACCOUNT_START_DATE, currentLocalDateTime())
            dateFormatUseCase(date)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, FormattedDate(currentLocalDateTime(), ""))

    fun setStartDate(value: LocalDate) {
        val date = value.atStartOfDayIn(TimeZone.currentSystemDefault())
        setAdditionalValue(Account.SAVING_ACCOUNT_START_DATE, date)
    }

    val endDate = _additionalInfo
        .map {
            val date =
                getAdditionalValue(it, Account.SAVING_ACCOUNT_END_DATE, currentLocalDateTime())
            dateFormatUseCase(date)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, FormattedDate(currentLocalDateTime(), ""))

    fun setEndDate(value: LocalDate) {
        val date = value.atStartOfDayIn(TimeZone.currentSystemDefault())
        setAdditionalValue(Account.SAVING_ACCOUNT_END_DATE, date)
    }

    private fun <T> getAdditionalValue(name: String?, defaultValue: T): T =
        getAdditionalValue(_additionalInfo.value, name, defaultValue)

    private fun <T> getAdditionalValue(info: String?, name: String?, defaultValue: T): T {
        return AccountHelper.getValue(info, name, defaultValue)
    }

    private fun <T> setAdditionalValue(name: String?, value: T) {
        val info = AccountHelper.setValue(_additionalInfo.value, name, value)
        savedStateHandle["additional_info"] = info
    }

    init {
        viewModelScope.launch {
            _accountIdFlow.filter { it.isNotEmpty() }.collect {
                database.accountDao.get(it)?.let { account ->
                    name = account.name
                    setType(account.type)
                    isOpen = account.isOpen
                    considerBalance = account.isConsiderBalance
                    description = account.description ?: ""
                    setImage(account.image)
                    savedStateHandle["additional_info"] = account.additionalInfo
                    savedStateHandle["currencyId"] = account.currencyId
                }
            }
        }
    }
}
