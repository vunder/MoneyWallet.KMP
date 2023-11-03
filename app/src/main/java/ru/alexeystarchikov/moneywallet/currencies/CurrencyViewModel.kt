package ru.alexeystarchikov.moneywallet.currencies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateStatus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isEmpty
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfo
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfoRepository
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

@HiltViewModel
class CurrencyViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val currencyInfoRepository: CurrencyInfoRepository
) : ViewModel() {
    private var _currencyId: UUID = emptyGuid()
    private val _currencyNameFlow = MutableStateFlow("")
    val currencyName
        get() = _currencyNameFlow.asStateFlow()

    private val _isoCodeFlow = MutableStateFlow("")
    val isoCode
        get() = _isoCodeFlow.asStateFlow()

    private val _suffixFlow = MutableStateFlow("")
    val suffix
        get() = _suffixFlow.asStateFlow()

    private val _prefixOrSuffixFlow = MutableStateFlow(false)
    val prefixOrSuffix
        get() = _prefixOrSuffixFlow.asStateFlow()

    private val _digitsFlow = MutableStateFlow(2)
    val digits
        get() = _digitsFlow.asStateFlow()

    private var _rateChanged = false
    private val _rateFlow = MutableStateFlow(1.0)
    val rate
        get() = _rateFlow.asStateFlow()

    private val _rateUpdateStatusFlow = MutableStateFlow<RateUpdateStatus>(RateUpdateStatus.None)
    val rateUpdateStatus
        get() = _rateUpdateStatusFlow.asStateFlow()

    val currencies
        get() =
            currencyInfoRepository.getCurrencyList()
                .catch { emptyList<CurrencyInfo>() }
                .map { it.toPersistentList() }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), persistentListOf())

    fun setCurrencyName(value: String) =
        _currencyNameFlow.update { value }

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
                    _rateUpdateStatusFlow.update { RateUpdateStatus.RateUpdateError }
                    CrashesHelper.logError(throwable, "CurrencyViewModel.refreshRate")
                }
                .onStart { _rateUpdateStatusFlow.update { RateUpdateStatus.Updating } }
                .onCompletion { _rateUpdateStatusFlow.update { RateUpdateStatus.Updated } }
                .collect { rateInfo ->
                    val multiplier = 10.0.pow(max(_digitsFlow.value, 1) * 2)
                    withContext(Dispatchers.Main) {
                        if (rateInfo == null || rateInfo.code.isBlank()) {
                            _rateUpdateStatusFlow.update { RateUpdateStatus.RateNotFoundError }
                        } else {
                            setRate((rateInfo.rate * multiplier).roundToInt() / multiplier)
                        }
                    }
                }
        }
    }

    fun setCurrencyId(value: UUID) {
        _currencyId = value
        val currency = if (_currencyId.isNotEmpty()) database.currencyDao[_currencyId]
            ?: Currency() else Currency()
        _currencyNameFlow.update { currency.name }
        _isoCodeFlow.update { currency.isoCode }
        _suffixFlow.update { currency.suffix ?: "" }
        _prefixOrSuffixFlow.update { currency.isPrefix }
        _digitsFlow.update { currency.digits }

        val model = database.currencyRateDao[_currencyId]
        val currentRate = model?.rate ?: 1.0
        val multiplier = 10.0.pow(max(currency.digits, 1) * 2)
        _rateChanged = false
        _rateFlow.update { (currentRate * multiplier).roundToInt() / multiplier }
    }

    fun trySaveCurrency(): Boolean {
        val currency = Currency(
            id = _currencyId,
            name = _currencyNameFlow.value,
            isoCode = _isoCodeFlow.value,
            suffix = _suffixFlow.value,
            isPrefix = _prefixOrSuffixFlow.value,
            digits = _digitsFlow.value,
            isMain = false
        )
//        binding.currencyName.error =
//            if (mCurrency?.name.isNullOrBlank()) getString(R.string.currency_save_error_empty_name) else null
//        binding.currencyIsoCode.error =
//            if (mCurrency?.isoCode.isNullOrBlank()) getString(R.string.currency_save_error_empty_iso_code) else null
//        binding.currencySuffix.error =
//            if (mCurrency?.suffix.isNullOrBlank()) getString(R.string.currency_save_error_empty_suffix) else null
        if (!currency.isValid) return false

//        val rateText = binding.currencyExchangeRate.text?.toString() ?: ""
//        var rate: Double
//        try {
//            rate = abs(rateText.toDouble())
//            binding.currencyExchangeRate.error = null
//        } catch (nfe: NumberFormatException) {
//            binding.currencyExchangeRate.error =
//                String.format(getString(R.string.currency_save_error_parse_rate), rateText)
//            return
//        }
//        if (rate == 0.0) {
//            rate = 1.0
//        }
        if (currency.id.isEmpty()) {
            //Creating new mCurrency
            database.currencyDao.add(currency)
            database.currencyRateDao.add(
                CurrencyRate(
                    Calendar.getInstance(Locale.getDefault()).time,
                    _rateFlow.value,
                    currency
                )
            )
        } else {
            if (_rateChanged) {
                database.currencyRateDao.add(
                    CurrencyRate(
                        Calendar.getInstance(Locale.getDefault()).time,
                        _rateFlow.value,
                        currency
                    )
                )
            }
            database.currencyDao.update(currency)
        }

        return true
    }
}
