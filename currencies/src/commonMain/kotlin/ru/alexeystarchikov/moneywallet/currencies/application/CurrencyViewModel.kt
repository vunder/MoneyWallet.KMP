package ru.alexeystarchikov.moneywallet.currencies.application

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyInfoRepository
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateEvent
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.uuid.Uuid

@Stable
class CurrencyViewModel(
    private val database: IMoneyWalletDatabase,
    private val currencyInfoRepository: CurrencyInfoRepository,
    private val crashLogger: CrashLogger
) : ViewModel() {
    private var _currencyId: Uuid = emptyGuid()
    val isNew get() = _currencyId.isEmpty()

    private val _currencyNameFlow = MutableStateFlow("")
    val currencyName = _currencyNameFlow.asStateFlow()

    private val _isoCodeFlow = MutableStateFlow("")
    val isoCode = _isoCodeFlow.asStateFlow()

    private val _suffixFlow = MutableStateFlow("")
    val suffix = _suffixFlow.asStateFlow()

    private val _prefixOrSuffixFlow = MutableStateFlow(false)
    val prefixOrSuffix = _prefixOrSuffixFlow.asStateFlow()

    private val _digitsFlow = MutableStateFlow(2)
    val digits = _digitsFlow.asStateFlow()

    private var _rateChanged = false
    private val _rateFlow = MutableStateFlow(1.0)
    val rate = _rateFlow.asStateFlow()

    private val _rateUpdateStatusFlow = Channel<RateUpdateEvent>(Channel.BUFFERED)
    val rateUpdateStatus = _rateUpdateStatusFlow.receiveAsFlow()

    val currencies =
        currencyInfoRepository.getCurrencyList()
            .catch {
                crashLogger.logError(
                    it,
                    "CurrencyViewModel.currencies -> currencyInfoRepository.getCurrencyList()"
                )
                emit(emptyList())
            }
            .map { it.toImmutableList() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), persistentListOf())

    fun setCurrencyName(value: String) {
        Log.d("", "setCurrencyName=$value")
        _currencyNameFlow.update { value }
    }

    fun setIsoCode(value: String) =
        _isoCodeFlow.update { value }

    fun setSuffix(value: String) =
        _suffixFlow.update { value }

    fun setPrefixOrSuffix(value: Boolean) =
        _prefixOrSuffixFlow.update { value }

    fun setDigits(value: Int) =
        _digitsFlow.update { value }

    fun setRate(value: Double) {
        _rateChanged = true
        _rateFlow.update { value }
    }

    fun refreshRate() {
        if (_isoCodeFlow.value.isBlank())
            return

        viewModelScope.launch {
            val main = database.currencyRepo.mainCurrency.first()
            currencyInfoRepository.getCurrencyRate(_isoCodeFlow.value, main.isoCode)
                .catch { throwable ->
                    Log.d("", "refreshRate: getCurrencyRate error ${throwable.message}")
                    _rateUpdateStatusFlow.send(RateUpdateEvent.Error(throwable.message ?: ""))
                    crashLogger.logError(throwable, "CurrencyViewModel.refreshRate")
                }
                .onStart { _rateUpdateStatusFlow.send(RateUpdateEvent.GettingValue) }
                .collect { rateInfo ->
                    Log.d(
                        "",
                        "refreshRate: getCurrencyRate result code=${rateInfo?.code} rate=${rateInfo?.rate}"
                    )
                    val multiplier = 10.0.pow(max(_digitsFlow.value, 1) * 2)
                    if (rateInfo == null || rateInfo.code.isBlank()) {
                        _rateUpdateStatusFlow.send(RateUpdateEvent.NotFound(_isoCodeFlow.value))
                    } else {
                        setRate((rateInfo.rate * multiplier).roundToInt() / multiplier)
                        _rateUpdateStatusFlow.send(RateUpdateEvent.Updated())
                    }
                }
        }
    }

    fun setCurrencyId(value: Uuid) = viewModelScope.launch(Dispatchers.IO) {
        _currencyId = value
        val currency = if (_currencyId.isNotEmpty()) database.currencyDao.get(_currencyId)
            ?: Currency() else Currency()
        _currencyNameFlow.update { currency.name }
        _isoCodeFlow.update { currency.isoCode }
        _suffixFlow.update { currency.suffix ?: "" }
        _prefixOrSuffixFlow.update { currency.isPrefix }
        _digitsFlow.update { currency.digits }

        val model = database.currencyRateDao.get(_currencyId)
        val currentRate = model?.rate ?: 1.0
        val multiplier = 10.0.pow(max(currency.digits, 1) * 2)
        _rateChanged = false
        _rateFlow.update { (currentRate * multiplier).roundToInt() / multiplier }
    }

    fun saveCurrency(onSave: () -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val currency = Currency(
            id = if (_currencyId.isEmpty()) Uuid.new() else _currencyId,
            name = _currencyNameFlow.value,
            isoCode = _isoCodeFlow.value,
            suffix = _suffixFlow.value,
            isPrefix = _prefixOrSuffixFlow.value,
            digits = _digitsFlow.value,
            isMain = false
        )
        if (!currency.isValid)
            return@launch

        if (_currencyId.isEmpty()) {
            //Creating new mCurrency
            database.currencyDao.add(currency)
            database.currencyRateDao.add(
                CurrencyRate(
                    id = Uuid.new(),
                    date = currentLocalDateTime(),
                    rate = _rateFlow.value,
                    parentCurrencyId = currency.id
                )
            )
        } else {
            if (_rateChanged) {
                database.currencyRateDao.add(
                    CurrencyRate(
                        id = Uuid.new(),
                        date = currentLocalDateTime(),
                        rate = _rateFlow.value,
                        parentCurrencyId = currency.id
                    )
                )
            }
            database.currencyDao.update(currency)
        }

        onSave()
    }
}
