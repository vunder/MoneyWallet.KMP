package ru.alexeystarchikov.moneywallet.accounts.application

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountEditError
import ru.alexeystarchikov.moneywallet.accounts.domain.CurrencyUiModel
import ru.alexeystarchikov.moneywallet.accounts.domain.DateFormatUseCase
import ru.alexeystarchikov.moneywallet.accounts.domain.FormattedDate
import ru.alexeystarchikov.moneywallet.accounts.domain.InterestTier
import ru.alexeystarchikov.moneywallet.accounts.domain.InterestTiers
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.extensions.convertToBigDecimal
import ru.alexeystarchikov.moneywallet.extensions.convertToString
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.format
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.io.encoding.Base64
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class)
class AccountEditViewModel(
    private val database: IMoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage,
    private val savedStateHandle: SavedStateHandle,
    private val dateFormatUseCase: DateFormatUseCase,
    private val widgetHelper: WidgetHelper,
    private val platform: Platform,
    private val timeService: TimeService
) : ViewModel() {
    private val _accountIdFlow = MutableStateFlow(emptyGuid())
    private val _balance =
        savedStateHandle.getStateFlow("balance", BigDecimal.ZERO.convertToString())
    private val _currency = savedStateHandle.getStateFlow("currency_id", emptyGuid().asString())
        .map { it.toUUID() }
        .flatMapLatest { id ->
            if (id.isEmpty())
                database.currencyRepo.mainCurrency
            else
                database.currencyRepo.observeAll.map { l -> l.first { it.id == id } }
        }
    private val _additionalInfo = savedStateHandle.getStateFlow<String?>("additional_info", null)

    fun setId(value: Uuid) = _accountIdFlow.update { value }

    /** Whether the user edited the account since it was opened, loaded or saved */
    val changed = savedStateHandle.getStateFlow("changed", false)

    fun discardChanges() {
        savedStateHandle["changed"] = false
    }

    /** Sets a value edited by the user, marking the account changed if the value differs */
    private fun edit(key: String, value: Any?) {
        if (savedStateHandle.get<Any?>(key) != value) {
            savedStateHandle[key] = value
            savedStateHandle["changed"] = true
        }
    }

    val isNewAccount = _accountIdFlow.map { it.isEmpty() }
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    val name = savedStateHandle.getStateFlow("name", "")
    fun setName(value: String) = edit("name", value)

    val type = savedStateHandle.getStateFlow("type", AccountType.Cash.name)
        .map { AccountType.valueOf(it) }

    val isOpen = savedStateHandle.getStateFlow("is_open", true)
    fun setIsOpen(value: Boolean) = edit("is_open", value)

    val considerBalance = savedStateHandle.getStateFlow("consider_balance", true)
    fun setConsiderBalance(value: Boolean) = edit("consider_balance", value)

    val description = savedStateHandle.getStateFlow("description", "")
    fun setDescription(value: String) = edit("description", value)

    val image = savedStateHandle.getStateFlow<String?>("image", null)
        .map { x -> x?.let { Base64.decode(it) } }

    private val _saveError = Channel<AccountEditError>()
    val saveError = _saveError.receiveAsFlow()

    val balanceText = combine(
        _accountIdFlow,
        _currency,
        _balance.map { it.convertToBigDecimal() },
        preferenceAccessor.preserveDecimalsFlow
    ) { id, currency, balance, preserveDecimals ->
        if (id.isNotEmpty())
            ""
        else
            balance.formatWith(platform, currency, preserveDecimals)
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

    fun setCurrencyId(value: Uuid) = edit("currency_id", value.asString())

    fun setBalance(value: BigDecimal) = edit("balance", value.convertToString())

    fun getBalanceValue(): BigDecimal = _balance.value.convertToBigDecimal()

    fun setType(value: AccountType) {
        // The default type isn't stored until it changes
        if ((savedStateHandle.get<String>("type") ?: AccountType.Cash.name) != value.name) {
            edit("type", value.name)
            edit("additional_info", null)
        }
    }

    fun setImage(value: ByteArray?) = edit("image", value?.let { Base64.encode(it) })

    fun save(memoText: String, onSave: () -> Unit) =
        viewModelScope.launch(Dispatchers.IO) {
            if (name.value.trim().isEmpty()) {
                _saveError.send(AccountEditError.EmptyName)
                return@launch
            }

            val accountId = _accountIdFlow.value
            val accountModel =
                if (accountId.isNotEmpty()) database.accountDao.get(accountId) else Account()
            if (accountId.isNotEmpty()) {
                val hadInterest = InterestTiers.fromAdditionalInfo(accountModel?.additionalInfo).hasInterest
                if (hadInterest && !InterestTiers.fromAdditionalInfo(_additionalInfo.value).hasInterest) {
                    database.scheduledTransactionDao.getAccountInterestSchedule(accountId)?.let {
                        if (it.isExecuteAutomatically) {
                            it.isExecuteAutomatically = false
                            database.scheduledTransactionDao.update(it)
                        }
                    }
                }
            }
            accountModel!!.name = name.value.trim()
            accountModel.type = type.first()
            accountModel.isOpen = isOpen.value
            accountModel.isConsiderBalance = considerBalance.value
            accountModel.description = description.value.trim().ifBlank { null }
            accountModel.additionalInfo = _additionalInfo.value
            accountModel.currencyId = currency.value.id
            accountModel.image = image.first()
            if (accountId.isNotEmpty()) {
                val dbAccount = database.accountDao.getLive(accountId).first()!!
                val needResetDashboard =
                    dbAccount.isConsiderBalance != accountModel.isConsiderBalance
                database.accountDao.update(accountModel)
                if (needResetDashboard)
                    dashboardStorage.reset()
            } else {
                accountModel.id = Uuid.new()
                database.accountDao.addAccount(accountModel)
                if (getBalanceValue().abs() > BigDecimal.fromDouble(1e-6)) {
                    val transaction = Transaction(
                        id = Uuid.new(),
                        amount = getBalanceValue(),
                        accountId = accountModel.id,
                        isConfirmed = true,
                        memo = memoText
                    )
                    database.transactionDao.add(transaction)
                    widgetHelper.updateAllWidgets()
                    val newTransactionNotification =
                        ModelFactory.toNotification(database, transaction)
                    GlobalBus.post(TransactionNotificationPair(null, newTransactionNotification))
                }
            }
            GlobalBus.post(DataChangeNotification("Account", accountModel))

            discardChanges()
            onSave()
        }

    // Bank account
    /** Formatted (lower bound, rate) pairs of the tiered rate */
    val interestTierTexts = combine(_currency, _additionalInfo) { currency, info ->
        InterestTiers.fromAdditionalInfo(info).tiers.map { it.from.format(currency.digits) to it.rate.format(currency.digits) }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun getIncomeTaxValue(): Double = this.getAdditionalValue(Account.INCOME_TAX, 0.0)
    val incomeTax = combine(
        _currency,
        _additionalInfo
    ) { currency, _ ->
        getIncomeTaxValue().format(currency.digits)
    }.stateIn(viewModelScope, SharingStarted.Lazily, "")

    fun setInterestRateValue(value: Double) = setInterestTierRate(0, value)

    val interestTiers = _additionalInfo
        .map { InterestTiers.fromAdditionalInfo(it).tiers }
        .stateIn(viewModelScope, SharingStarted.Eagerly, InterestTiers.fromAdditionalInfo(_additionalInfo.value).tiers)

    private fun currentTiers() = InterestTiers.fromAdditionalInfo(_additionalInfo.value).tiers

    private suspend fun setTiers(tiers: List<InterestTier>) =
        edit("additional_info", InterestTiers(tiers).writeToAdditionalInfo(_additionalInfo.first()))

    fun setInterestTierRate(index: Int, rate: Double) = viewModelScope.launch {
        if (rate < 0) return@launch
        val tiers = currentTiers()
        if (index in tiers.indices) setTiers(tiers.toMutableList().also { it[index] = it[index].copy(rate = rate) })
    }

    /** Only the first tier starts at 0; other lower bounds must be positive and unique */
    fun setInterestTierFrom(index: Int, from: Double) = viewModelScope.launch {
        val tiers = currentTiers()
        if (index !in tiers.indices || index == 0 || from <= 0 || tiers.any { it.from == from }) return@launch
        setTiers(tiers.toMutableList().also { it[index] = it[index].copy(from = from) })
    }

    fun addInterestTier() = viewModelScope.launch {
        val tiers = currentTiers()
        val last = tiers.last()
        setTiers(tiers + InterestTier(last.from + NEW_TIER_STEP, last.rate))
    }

    fun removeInterestTier(index: Int) = viewModelScope.launch {
        val tiers = currentTiers()
        if (index in tiers.indices && index > 0) setTiers(tiers.filterIndexed { i, _ -> i != index })
    }

    fun setIncomeTaxValue(value: Double) =
        this.setAdditionalValue(Account.INCOME_TAX, value)

    // Credit card
    fun getCreditLimitValue(): BigDecimal =
        this.getAdditionalValue(Account.CREDIT_LIMIT_INFO, BigDecimal.ZERO)

    val creditLimit = combine(
        _currency,
        preferenceAccessor.preserveDecimalsFlow
    ) { currency, preserveDecimals ->
        getCreditLimitValue().formatWith(platform, currency, preserveDecimals)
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
        preferenceAccessor.preserveDecimalsFlow
    ) { currency, preserveDecimals ->
        getOverdraftValue().formatWith(platform, currency, preserveDecimals)
    }.stateIn(viewModelScope, SharingStarted.Lazily, "")

    fun setOverdraftValue(value: BigDecimal) =
        this.setAdditionalValue(Account.OVERDRAFT_INFO, value)

    // Deposit
    val startDate = _additionalInfo
        .map {
            val date =
                getAdditionalValue(
                    it,
                    Account.SAVING_ACCOUNT_START_DATE,
                    timeService.getLocalDateTime()
                )
            dateFormatUseCase(date)
        }
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            FormattedDate(timeService.getLocalDateTime(), "")
        )

    fun setStartDate(value: LocalDate) {
        val date = value.atStartOfDayIn(TimeZone.currentSystemDefault())
        setAdditionalValue(Account.SAVING_ACCOUNT_START_DATE, date)
    }

    val endDate = _additionalInfo
        .map {
            val date =
                getAdditionalValue(
                    it,
                    Account.SAVING_ACCOUNT_END_DATE,
                    timeService.getLocalDateTime()
                )
            dateFormatUseCase(date)
        }
        .stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            FormattedDate(timeService.getLocalDateTime(), "")
        )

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
        edit("additional_info", info)
    }

    init {
        viewModelScope.launch {
            _accountIdFlow
                .filter { it.isNotEmpty() }
                .flatMapLatest { database.accountDao.getLive(it) }
                .filterNotNull()
                .collect { account ->
                    // Loaded values are not user edits, so they don't mark the account changed
                    savedStateHandle["name"] = account.name
                    savedStateHandle["type"] = account.type.name
                    savedStateHandle["is_open"] = account.isOpen
                    savedStateHandle["consider_balance"] = account.isConsiderBalance
                    savedStateHandle["description"] = account.description ?: ""
                    savedStateHandle["image"] = account.image?.let { Base64.encode(it) }
                    savedStateHandle["additional_info"] = account.additionalInfo
                    savedStateHandle["currency_id"] = account.currencyId.asString()
                }
        }
    }
}

/** Default gap for a newly added interest tier; the user edits it right after */
private const val NEW_TIER_STEP = 1000.0
