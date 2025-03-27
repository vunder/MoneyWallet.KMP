package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.accounts.domain.CurrencyUiModel
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyInfoRepository
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.format
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.roundBy
import ru.alexeystarchikov.moneywallet.helpers.toDouble
import ru.alexeystarchikov.moneywallet.helpers.toFloat
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.RefreshRateState
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.uuid.Uuid

class CurrencyTransferViewModel(
    private val database: MoneyWalletDatabase,
    private val currencyInfoRepository: CurrencyInfoRepository
) : ViewModel() {
    private var _sourceCurrencyIdFlow = MutableStateFlow(emptyGuid())
    private var _destCurrencyIdFlow = MutableStateFlow(emptyGuid())

    private var mSourceAmount: BigDecimal? = null
    private var mExchangeRate: BigDecimal? = null
    private var mRevertRate = false

    private var mDestCurrency: Currency? = null

    //Left currency info
    private val _currencyCodeFlow = MutableStateFlow("")

    //Right currency info
    private val _exchangeRateTextFlow = MutableStateFlow("")
    private val _exchangeCodeFlow = MutableStateFlow("")

    //Source amount info
    private val _sourceAmountFlow = MutableStateFlow(BigDecimal.ZERO)

    //Result amount info
    private val _destAmountFlow = MutableStateFlow(BigDecimal.ZERO)

    // Refresh rate state
    private val _refreshRateState = MutableStateFlow<RefreshRateState>(RefreshRateState.None)
    val refreshRateState = _refreshRateState.asStateFlow()

    fun init(
        sourceAmount: BigDecimal,
        sourceAccountId: Uuid,
        destAccountId: Uuid,
        destAmount: BigDecimal?
    ) = viewModelScope.launch(Dispatchers.IO) {
        _sourceAmountFlow.update { sourceAmount }
        mSourceAmount = sourceAmount
        val sourceCurrency = database.currencyDao.getForAccount(sourceAccountId) ?: return@launch
        mDestCurrency = database.currencyDao.getForAccount(destAccountId)
        _sourceCurrencyIdFlow.update { sourceCurrency.id }
        _destCurrencyIdFlow.update { mDestCurrency!!.id }
        _sourceAmountFlow.update { mSourceAmount!!.abs() }
        val rate1 = database.currencyRateDao.getRateForCurrency(sourceCurrency.id)
        val rate2 = database.currencyRateDao.getRateForCurrency(mDestCurrency!!.id)
        val digits =
            2 * if (!sourceCurrency.isMain) sourceCurrency.digits else mDestCurrency!!.digits
        if (sourceCurrency.isMain || mDestCurrency!!.isMain) {
            _currencyCodeFlow.update { if (!sourceCurrency.isMain) sourceCurrency.isoCode else mDestCurrency!!.isoCode }
            _exchangeCodeFlow.update { if (!sourceCurrency.isMain) mDestCurrency!!.isoCode else sourceCurrency.isoCode }
            mExchangeRate = BigDecimal.fromDouble(if (!sourceCurrency.isMain) rate1 else rate2)
            mRevertRate = sourceCurrency.isMain
        } else {
            _currencyCodeFlow.update { sourceCurrency.isoCode }
            _exchangeCodeFlow.update { mDestCurrency!!.isoCode }
            mExchangeRate = BigDecimal.fromDouble(rate1 / rate2)
            mRevertRate = false
        }
        mExchangeRate = mExchangeRate!!.roundBy(digits)
        _exchangeRateTextFlow.update {
            String.format(
                Locale.getDefault(),
                "%." + mDestCurrency!!.digits * 2 + "f",
                mExchangeRate!!.toFloat()
            ).trimEnd(
                '0',
                (NumberFormat.getNumberInstance(Locale.getDefault()) as DecimalFormat).decimalFormatSymbols.decimalSeparator
            )
        }
        var destinationAmount = destAmount
        if (destinationAmount == null) {
            destinationAmount =
                if (mRevertRate)
                    if (mExchangeRate!!.compareTo(BigDecimal.ZERO) != 0)
                        mSourceAmount!!.divide(mExchangeRate!!)
                    else
                        mSourceAmount
                else
                    mSourceAmount!!.multiply(mExchangeRate!!)
            mSourceAmount!!.multiply(mExchangeRate!!)
            destinationAmount = destinationAmount!!.roundBy(mDestCurrency!!.digits)
        }
        _destAmountFlow.update { destinationAmount }
    }

    fun updateRate(value: String) {
        val rate = parseDouble(value)
        updateRate(rate, false)
        _exchangeRateTextFlow.update { value }
    }

    private fun parseDouble(value: String): Double {
        var v = value
        var rate: Double
        try {
            rate = v.toDouble()
        } catch (e1: NumberFormatException) {
            v = v.replace(",", ".")
            try {
                rate = v.toDouble()
            } catch (e2: NumberFormatException) {
                v = v.replace(".", ",")
                rate = try {
                    v.toDouble()
                } catch (e3: NumberFormatException) {
                    1.0
                }
            }
        }
        return rate
    }

    /**
     * Get rate value from the online currency exchange rate service
     */
    fun refreshRate() {
        if (_refreshRateState.value is RefreshRateState.Refreshing)
            return

        viewModelScope.launch {
            combine(sourceCurrency, destCurrency) { source, dest ->
                source to dest
            }
                .take(1)
                .onEach { (source, dest) ->
                    _refreshRateState.update { RefreshRateState.Refreshing }
                    currencyInfoRepository.getCurrencyRate(source.code, dest.code)
                        .catch {
                            CrashesHelper.logError(it, "CurrencyTransferViewModel.refreshRate")
                            _refreshRateState.update { RefreshRateState.Error("Error while getting rate for ${source.code}") }
                        }
                        .onCompletion {
                            _refreshRateState.update { RefreshRateState.Done }
                        }
                        .collect {
                            if (it == null || it.code.isBlank()) {
                                _refreshRateState.update { RefreshRateState.NoRate("Rate for ${source.code} not found") }
                            } else {
                                updateRate(if (mRevertRate) 1.0 / it.rate else it.rate, true)
                            }
                        }
                }
        }
    }

    private fun updateRate(rate: Double, raiseRate: Boolean) {
        if (abs(rate - mExchangeRate!!.toDouble()) > 1e-6) {
            mExchangeRate = BigDecimal.fromDouble(rate)
            mExchangeRate = mExchangeRate!!.roundBy(mDestCurrency!!.digits * 2)
            if (raiseRate) {
                _exchangeRateTextFlow.update {
                    String.format(
                        Locale.getDefault(),
                        "%." + mDestCurrency!!.digits * 2 + "f",
                        mExchangeRate!!.toFloat()
                    ).trimEnd(
                        '0',
                        (NumberFormat.getNumberInstance(Locale.getDefault()) as DecimalFormat).decimalFormatSymbols.decimalSeparator
                    )
                }
            }
            var destAmount =
                if (mRevertRate)
                    if (mExchangeRate!!.compareTo(BigDecimal.ZERO) != 0)
                        mSourceAmount!!.divide(mExchangeRate!!)
                    else
                        mSourceAmount
                else
                    mSourceAmount!!.multiply(mExchangeRate!!)
            destAmount = destAmount!!.roundBy(mDestCurrency!!.digits)
            _destAmountFlow.update { destAmount }
        }
    }

    fun updateAmount(value: String) {
        var v = value
        var amount: Double
        try {
            amount = v.toDouble()
        } catch (e1: NumberFormatException) {
            v = v.replace(",", ".")
            try {
                amount = v.toDouble()
            } catch (e2: NumberFormatException) {
                v = v.replace(".", ",")
                amount = try {
                    v.toDouble()
                } catch (e3: NumberFormatException) {
                    _destAmountFlow.value.toDouble()
                }
            }
        }
        var destAmount = _destAmountFlow.value
        if (abs(amount - destAmount.abs().toDouble()) > 1e-6) {
            destAmount = BigDecimal.fromDouble(amount)
            if (mSourceAmount!! < BigDecimal.ZERO) {
                destAmount = destAmount.negate()
            }
            //            mDestAmountText.postValue(String.format(Locale.getDefault(), "%." + mDestCurrency.getDigits() +"f", mDestAmount.abs().floatValue()));
            _destAmountFlow.update { destAmount }
            mExchangeRate =
                if (mRevertRate)
                    if (destAmount.compareTo(BigDecimal.ZERO) != 0)
                        mSourceAmount!!.divide(destAmount)
                    else
                        mSourceAmount
                else
                    destAmount.divide(mSourceAmount!!).abs()
            mExchangeRate = mExchangeRate!!.roundBy(mDestCurrency!!.digits * 2)
            _exchangeRateTextFlow.update {
                String.format(
                    Locale.getDefault(),
                    "%." + mDestCurrency!!.digits * 2 + "f",
                    mExchangeRate!!.toFloat()
                ).trimEnd(
                    '0',
                    (NumberFormat.getNumberInstance(Locale.getDefault()) as DecimalFormat).decimalFormatSymbols.decimalSeparator
                )
            }
        }
    }

    fun sourceAmountText() = _sourceAmountFlow.map { it.abs().toString() }
    val sourceCurrency = _sourceCurrencyIdFlow
        .filter { it.isNotEmpty() }
        .map { database.currencyDao.get(it)!! }
        .map { it.toUiModel() }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(1000),
            CurrencyUiModel(emptyGuid(), "", "", "", 0)
        )

    fun currencyCode() = _currencyCodeFlow.asStateFlow()
    fun rateText() = _exchangeRateTextFlow.asStateFlow()
    fun rateCode() = _exchangeCodeFlow.asStateFlow()
    fun destAmount() = _destAmountFlow.asStateFlow()
    fun destAmountText() = combine(
        _destCurrencyIdFlow.filter { it.isNotEmpty() }.map { database.currencyDao.get(it)!! },
        _destAmountFlow
    ) { currency, amount ->
        amount.abs().toDouble().format(currency.digits)
    }

    val destCurrency = _destCurrencyIdFlow
        .filter { it.isNotEmpty() }
        .map { database.currencyDao.get(it)!! }
        .map { it.toUiModel() }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(1000),
            CurrencyUiModel(emptyGuid(), "", "", "", 0)
        )

    private fun Currency.toUiModel() =
        CurrencyUiModel(id, name, isoCode, suffix ?: "", digits)
}