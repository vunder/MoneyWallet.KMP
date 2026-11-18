package ru.alexeystarchikov.moneywallet.transaction_edit.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyInfoRepository
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.extensions.roundBy
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.helpers.format
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.CurrencyTransferUiState
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.RefreshRateState
import kotlin.math.abs
import kotlin.uuid.Uuid

class CurrencyTransferViewModel(
    private val database: IMoneyWalletDatabase,
    private val currencyInfoRepository: CurrencyInfoRepository,
    private val platform: Platform,
    private val crashLogger: CrashLogger
) : ViewModel() {
    private val _uiState = MutableStateFlow(CurrencyTransferUiState.EMPTY)

    private var mSourceAmount: BigDecimal? = null
    private var mExchangeRate: BigDecimal? = null
    private var mRevertRate = false

    private var sourceCurrencyCode: String = ""
    private var destCurrencyCode: String = ""
    private var sourceCurrencyDigits: Int = 2
    private var destCurrencyDigits = 2

    //Right currency info
    private val _exchangeRateTextFlow = MutableStateFlow("")

    //Result amount info
    private val _destAmountFlow = MutableStateFlow(BigDecimal.ZERO)

    fun init(
        sourceAmount: BigDecimal,
        sourceAccountId: Uuid,
        destAccountId: Uuid,
        destAmount: BigDecimal?
    ) = viewModelScope.launch(Dispatchers.IO) {
        mSourceAmount = BigDecimal.fromBigDecimal(
            sourceAmount,
            BigDecimalTypeConverter.DECIMAL_MODE
        )
        val sourceCurrency = database.currencyDao.getForAccount(sourceAccountId) ?: return@launch
        sourceCurrencyCode = sourceCurrency.isoCode
        sourceCurrencyDigits = sourceCurrency.digits
        val destCurrency = database.currencyDao.getForAccount(destAccountId) ?: return@launch
        destCurrencyCode = destCurrency.isoCode
        destCurrencyDigits = destCurrency.digits

        val rate1 = database.currencyRateDao.getRateForCurrency(sourceCurrency.id)
        val rate2 = database.currencyRateDao.getRateForCurrency(destCurrency.id)
        val digits =
            2 * if (!sourceCurrency.isMain) sourceCurrencyDigits else destCurrencyDigits
        val s: Currency
        val d: Currency
        if (sourceCurrency.isMain || destCurrency.isMain) {
            s = if (sourceCurrency.isMain && sourceAmount.isNegative || !sourceCurrency.isMain && !sourceAmount.isNegative) sourceCurrency else destCurrency
            d = if (sourceCurrency.isMain && sourceAmount.isNegative || !sourceCurrency.isMain && !sourceAmount.isNegative) destCurrency else sourceCurrency
            mExchangeRate = BigDecimal.fromDouble(if (!sourceCurrency.isMain) rate1 else rate2)
            mRevertRate = sourceCurrency.isMain
        } else {
            s = sourceCurrency
            d = destCurrency
            mExchangeRate = BigDecimal.fromDouble(rate1 / rate2)
            mRevertRate = false
        }

        mExchangeRate = mExchangeRate!!.roundBy(digits)
        _exchangeRateTextFlow.update {
            platform.formatNumber(mExchangeRate!!.toDouble(), destCurrencyDigits * 2)
                .trimEnd('0', platform.decimalSeparator.first())
        }
        var destinationAmount = destAmount
        if (destinationAmount == null) {
            destinationAmount =
                if (mRevertRate)
                    if (mExchangeRate!!.compareTo(BigDecimal.ZERO) != 0)
                        mSourceAmount!!.divide(
                            mExchangeRate!!,
                            BigDecimalTypeConverter.DECIMAL_MODE
                        )
                    else
                        mSourceAmount
                else
                    mSourceAmount!!.multiply(mExchangeRate!!)
            mSourceAmount!!.multiply(mExchangeRate!!)
            destinationAmount = destinationAmount!!.roundBy(destCurrencyDigits)
        }
        _destAmountFlow.update { destinationAmount }

        _uiState.update {
            it.copy(
                sourceCurrencyTitle = "${sourceCurrency.name}, ${sourceCurrency.isoCode}",
                destCurrencyTitle = "${destCurrency.name}, ${destCurrency.isoCode}",
                currencyCode = s.isoCode,
                exchangeCurrencyCode = d.isoCode,
                sourceAmountText = mSourceAmount!!.abs().toStringExpanded(),
                exchangeRateText = _exchangeRateTextFlow.value,
                amountText = destinationAmount.abs().toDouble().format(destCurrencyDigits)
            )
        }
    }

    fun updateRate(value: String) {
        parseRate(value)?.let { rate ->
            updateRate(rate, false)
        } ?: run {
            _uiState.update { it.copy(exchangeRateError = true) }
        }
    }


    /**
     * Get rate value from the online currency exchange rate service
     */
    fun refreshRate() {
        if (_uiState.value.refreshRateState is RefreshRateState.Refreshing)
            return

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(refreshRateState = RefreshRateState.Refreshing) }
            currencyInfoRepository.getCurrencyRate(
                sourceCurrencyCode,
                destCurrencyCode
            )
                .catch { error ->
                    crashLogger.logError(error, "CurrencyTransferViewModel.refreshRate")
                    _uiState.update { it.copy(refreshRateState = RefreshRateState.Error("Error while getting rate for $sourceCurrencyCode")) }
                }
                .onCompletion {
                    _uiState.update { it.copy(refreshRateState = RefreshRateState.Done) }
                }
                .collect { rateInfo ->
                    if (rateInfo == null || rateInfo.code.isBlank()) {
                        _uiState.update { it.copy(refreshRateState = RefreshRateState.NoRate("Rate for $sourceCurrencyCode not found")) }
                    } else {
                        updateRate(BigDecimal.fromDouble(if (mRevertRate) 1.0 / rateInfo.rate else rateInfo.rate), true)
                    }
                }
        }
    }

    private fun updateRate(rate: BigDecimal, raiseRate: Boolean) {
        val rounded = rate.roundBy(destCurrencyDigits * 2)
        if (rounded.compareTo(mExchangeRate!!) != 0) {
            mExchangeRate = rounded
            _exchangeRateTextFlow.update {
                platform.formatNumber(mExchangeRate!!.toDouble(), destCurrencyDigits * 2)
                    .trimEnd('0', platform.decimalSeparator.first())
            }
            var destAmount =
                if (mRevertRate)
                    if (mExchangeRate!!.compareTo(BigDecimal.ZERO) != 0)
                        mSourceAmount!!.divide(
                            mExchangeRate!!,
                            BigDecimalTypeConverter.DECIMAL_MODE
                        )
                    else
                        mSourceAmount
                else
                    mSourceAmount!!.multiply(mExchangeRate!!)
            destAmount = destAmount!!.roundBy(destCurrencyDigits)
            _destAmountFlow.update { destAmount }

            _uiState.update {
                it.copy(
                    exchangeRateError = false,
                    exchangeRateText = if (raiseRate) _exchangeRateTextFlow.value else it.exchangeRateText,
                    amountError = false,
                    amountText = _destAmountFlow.value.abs().toDouble().format(destCurrencyDigits)
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    exchangeRateError = false,
                    amountError = false
                )
            }
        }
    }

    fun updateAmount(value: String) {
        var v = value.removeSpaces()
        var amount: Double
        try {
            amount = v.toDouble()
        } catch (_: NumberFormatException) {
            v = v.replace(",", ".")
            try {
                amount = v.toDouble()
            } catch (_: NumberFormatException) {
                v = v.replace(".", ",")
                amount = try {
                    v.toDouble()
                } catch (_: NumberFormatException) {
//                    _destAmountFlow.value.toDouble()
                    _uiState.update {
                        it.copy(amountError = true)
                    }
                    return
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
                        mSourceAmount!!.divide(destAmount, BigDecimalTypeConverter.DECIMAL_MODE)
                    else
                        mSourceAmount
                else
                    destAmount.divide(mSourceAmount!!, BigDecimalTypeConverter.DECIMAL_MODE).abs()
            mExchangeRate = mExchangeRate!!.roundBy(destCurrencyDigits * 2)
            _exchangeRateTextFlow.update {
                platform.formatNumber(mExchangeRate!!.toDouble(), destCurrencyDigits * 2)
                    .trimEnd('0', platform.decimalSeparator.first())
            }
            _uiState.update {
                it.copy(
                    exchangeRateError = false,
                    exchangeRateText = _exchangeRateTextFlow.value,
                    amountError = false
                )
            }
        }
    }

    val destAmount = _destAmountFlow.asStateFlow()

    val uiState = _uiState.asStateFlow()

    private fun String.removeSpaces() =
        replace(Char(160).toString(), "").replace(" ", "")
}

/** The last `.` or `,` is the decimal separator; earlier ones must group digits by three. */
internal fun parseRate(value: String): BigDecimal? {
    val compact = value.filterNot { it.isWhitespace() || it == '\u00A0' || it == '\u202F' }
    val decimalAt = compact.lastIndexOfAny(charArrayOf('.', ','))
    val groups = (if (decimalAt >= 0) compact.take(decimalAt) else compact).split('.', ',')
    if (groups.drop(1).any { it.length != 3 }) return null
    val integer = groups.joinToString("")
    val fraction = if (decimalAt >= 0) compact.drop(decimalAt + 1) else ""
    if ((integer + fraction).let { it.isEmpty() || !it.all(Char::isDigit) }) return null
    return BigDecimal.parseString("${integer.ifEmpty { "0" }}.${fraction.ifEmpty { "0" }}")
}
