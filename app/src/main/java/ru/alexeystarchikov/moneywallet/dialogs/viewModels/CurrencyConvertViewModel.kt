package ru.alexeystarchikov.moneywallet.dialogs.viewModels

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal
import java.math.MathContext
import java.util.*
import javax.inject.Inject
import kotlin.math.abs

@HiltViewModel
class CurrencyConvertViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase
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

    fun init(
        sourceAmount: BigDecimal,
        sourceCurrencyId: UUID,
        destCurrencyId: UUID,
        destAmount: BigDecimal?
    ) {
        _sourceAmountFlow.update { sourceAmount }
        _sourceCurrencyIdFlow.update { sourceCurrencyId }
        _destCurrencyIdFlow.update { destCurrencyId }
        mSourceAmount = sourceAmount
        val dao = mDatabase.currencyDao
        val sourceCurrency = dao[sourceCurrencyId]!!
        mDestCurrency = dao[destCurrencyId]!!
        _sourceAmountFlow.update { mSourceAmount!!.abs() }
        val rate1 = mDatabase.currencyRateDao.getRateForCurrency(sourceCurrencyId)
        val rate2 = mDatabase.currencyRateDao.getRateForCurrency(destCurrencyId)
        val digits =
            2 * if (!sourceCurrency.isMain) sourceCurrency.digits else mDestCurrency!!.digits
        if (sourceCurrency.isMain || mDestCurrency!!.isMain) {
            _currencyCodeFlow.update { if (!sourceCurrency.isMain) sourceCurrency.isoCode else mDestCurrency!!.isoCode }
            _exchangeCodeFlow.update { if (!sourceCurrency.isMain) mDestCurrency!!.isoCode else sourceCurrency.isoCode }
            mExchangeRate = BigDecimal.valueOf(if (!sourceCurrency.isMain) rate1 else rate2)
            mRevertRate = sourceCurrency.isMain
        } else {
            _currencyCodeFlow.update { sourceCurrency.isoCode }
            _exchangeCodeFlow.update { mDestCurrency!!.isoCode }
            mExchangeRate = BigDecimal.valueOf(rate1 / rate2)
            mRevertRate = false
        }
        mExchangeRate = round(mExchangeRate!!, digits)
        _exchangeRateTextFlow.update {
            String.format(
                Locale.getDefault(),
                "%." + mDestCurrency!!.digits * 2 + "f",
                mExchangeRate!!.toFloat()
            )
        }
        var destinationAmount = destAmount
        if (destinationAmount == null) {
            destinationAmount =
                if (mRevertRate) if (mExchangeRate!!.compareTo(BigDecimal.ZERO) != 0) mSourceAmount!!.divide(
                    mExchangeRate,
                    MathContext.DECIMAL128
                ) else mSourceAmount else mSourceAmount!!.multiply(mExchangeRate)
            destinationAmount = round(destinationAmount!!, mDestCurrency!!.digits)
        }
        _destAmountFlow.update { destinationAmount }
    }

    fun updateRate(value: String) {
        val rate = parseDouble(value)
        updateRate(rate, false)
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

    fun updateRate(rate: Double) {
        updateRate(if (mRevertRate) 1.0 / rate else rate, true)
    }

    private fun updateRate(rate: Double, raiseRate: Boolean) {
        if (abs(rate - mExchangeRate!!.toDouble()) > 1e-6) {
            mExchangeRate = BigDecimal.valueOf(rate)
            mExchangeRate = round(mExchangeRate!!, mDestCurrency!!.digits * 2)
            if (raiseRate) {
                _exchangeRateTextFlow.update {
                    String.format(
                        Locale.getDefault(),
                        "%." + mDestCurrency!!.digits * 2 + "f",
                        mExchangeRate!!.toFloat()
                    )
                }
            }
            var destAmount =
                if (mRevertRate) if (mExchangeRate!!.compareTo(BigDecimal.ZERO) != 0) mSourceAmount!!.divide(
                    mExchangeRate,
                    MathContext.DECIMAL128
                ) else mSourceAmount else mSourceAmount!!.multiply(mExchangeRate)
            destAmount = round(destAmount!!, mDestCurrency!!.digits)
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
            destAmount = BigDecimal.valueOf(amount)
            if (mSourceAmount!! < BigDecimal.ZERO) {
                destAmount = destAmount.negate()
            }
            //            mDestAmountText.postValue(String.format(Locale.getDefault(), "%." + mDestCurrency.getDigits() +"f", mDestAmount.abs().floatValue()));
            _destAmountFlow.update { destAmount }
            mExchangeRate =
                if (mRevertRate) if (destAmount.compareTo(BigDecimal.ZERO) != 0) mSourceAmount!!.divide(
                    destAmount,
                    MathContext.DECIMAL128
                ) else mSourceAmount else destAmount.divide(
                    mSourceAmount,
                    MathContext.DECIMAL128
                ).abs()
            mExchangeRate = round(mExchangeRate!!, mDestCurrency!!.digits * 2)
            _exchangeRateTextFlow.update {
                String.format(
                    Locale.getDefault(),
                    "%." + mDestCurrency!!.digits * 2 + "f",
                    mExchangeRate!!.toFloat()
                )
            }
        }
    }

    fun sourceAmountText() = _sourceAmountFlow.map { it.abs().toString() }
    val sourceCurrency = _sourceCurrencyIdFlow.filter { it.isNotEmpty() }.map { mDatabase.currencyDao[it]!! }
    fun currencyCode() = _currencyCodeFlow.asStateFlow()
    fun rateText() = _exchangeRateTextFlow.asStateFlow()
    fun rateCode() = _exchangeCodeFlow.asStateFlow()
    fun destAmount() = _destAmountFlow.asStateFlow()
    fun destAmountText() = combine(
        _destCurrencyIdFlow.filter { it.isNotEmpty() }.map { mDatabase.currencyDao[it]!! },
        _destAmountFlow
    ) { currency, amount ->
        String.format(
            Locale.getDefault(),
            "%." + currency.digits + "f",
            amount.abs().toFloat()
        )
    }
    val destCurrency = _destCurrencyIdFlow.filter { it.isNotEmpty() }.map { mDatabase.currencyDao[it]!! }

    fun round(value: BigDecimal, decimalPoints: Int): BigDecimal {
        val scaled = value.scaleByPowerOfTen(decimalPoints).toLong()
        return BigDecimal.valueOf(scaled).scaleByPowerOfTen(-decimalPoints).stripTrailingZeros()
    }
}
