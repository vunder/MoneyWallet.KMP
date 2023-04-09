package ru.alexeystarchikov.moneywallet.dialogs.viewModels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfoRepository
import java.math.BigDecimal
import java.math.MathContext
import java.util.*
import javax.inject.Inject
import kotlin.math.abs

@HiltViewModel
class CurrencyConvertViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase
) : ViewModel() {
    fun init(sourceAmount: BigDecimal?, sourceCurrencyId: UUID, destCurrencyId: UUID, destAmount: BigDecimal?) {
        mSourceAmount = sourceAmount
        mDestAmount = destAmount
        val dao = mDatabase.currencyDao
        val sourceCurrency = dao[sourceCurrencyId]
        mDestCurrency = dao[destCurrencyId]
        mSourceCurrencyTitle.postValue(sourceCurrency!!.name + ", " + sourceCurrency.suffix)
        mDestCurrencyTitle.postValue(mDestCurrency!!.name + ", " + mDestCurrency!!.suffix)
        mSourceAmountText.postValue(mSourceAmount!!.abs().toString())
        mSourceCode.postValue(sourceCurrency.isoCode)
        mDestCode.postValue(mDestCurrency!!.isoCode)
        val rate1 = mDatabase.currencyRateDao.getRateForCurrency(sourceCurrencyId)
        val rate2 = mDatabase.currencyRateDao.getRateForCurrency(destCurrencyId)
        val digits =
            2 * if (!sourceCurrency.isMain) sourceCurrency.digits else mDestCurrency!!.digits
        if (sourceCurrency.isMain || mDestCurrency!!.isMain) {
            mCurrencyCode.postValue(if (!sourceCurrency.isMain) sourceCurrency.isoCode else mDestCurrency!!.isoCode)
            mExchangeCode.postValue(if (!sourceCurrency.isMain) mDestCurrency!!.isoCode else sourceCurrency.isoCode)
            mExchangeRate = BigDecimal.valueOf(if (!sourceCurrency.isMain) rate1 else rate2)
            mRevertRate = sourceCurrency.isMain
        } else {
            mCurrencyCode.postValue(sourceCurrency.isoCode)
            mExchangeCode.postValue(mDestCurrency!!.isoCode)
            mExchangeRate = BigDecimal.valueOf(rate1 / rate2)
            mRevertRate = false
        }
        mExchangeRate = round(mExchangeRate, digits)
        mExchangeRateText.postValue(
            String.format(
                Locale.getDefault(),
                "%." + mDestCurrency!!.digits * 2 + "f",
                mExchangeRate!!.toFloat()
            )
        )
        if (mDestAmount == null) {
            mDestAmount =
                if (mRevertRate) if (mExchangeRate!!.compareTo(BigDecimal.ZERO) != 0) mSourceAmount!!.divide(
                    mExchangeRate,
                    MathContext.DECIMAL128
                ) else mSourceAmount else mSourceAmount!!.multiply(mExchangeRate)
            mDestAmount = round(mDestAmount, mDestCurrency!!.digits)
        }
        mDestAmountText.postValue(
            String.format(
                Locale.getDefault(),
                "%." + mDestCurrency!!.digits + "f",
                mDestAmount!!.abs().toFloat()
            )
        )
        mDestAmountLiveData.postValue(mDestAmount)
    }

    private var mSourceAmount: BigDecimal? = null
    private var mDestAmount: BigDecimal? = null
    private var mExchangeRate: BigDecimal? = null
    private var mRevertRate = false

    //    private int mSourceId;
    //    private int mDestId;
    //    private Currency mSourceCurrency;
    private var mDestCurrency: Currency? = null

    //Brief info
    private val mSourceCurrencyTitle = MutableLiveData<String>()
    private val mDestCurrencyTitle = MutableLiveData<String>()

    //Left currency info
    private val mCurrencyCode = MutableLiveData<String>()

    //Right currency info
    private val mExchangeRateText = MutableLiveData<String>()
    private val mExchangeCode = MutableLiveData<String>()

    //Source amount info
    private val mSourceAmountText = MutableLiveData<String>()
    private val mSourceCode = MutableLiveData<String>()

    //Result amount info
    private val mDestAmountLiveData = MutableLiveData<BigDecimal?>()
    private val mDestAmountText = MutableLiveData<String>()
    private val mDestCode = MutableLiveData<String>()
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
            mExchangeRate = round(mExchangeRate, mDestCurrency!!.digits * 2)
            if (raiseRate) {
                mExchangeRateText.postValue(
                    String.format(
                        Locale.getDefault(),
                        "%." + mDestCurrency!!.digits * 2 + "f",
                        mExchangeRate!!.toFloat()
                    )
                )
            }
            mDestAmount =
                if (mRevertRate) if (mExchangeRate!!.compareTo(BigDecimal.ZERO) != 0) mSourceAmount!!.divide(
                    mExchangeRate,
                    MathContext.DECIMAL128
                ) else mSourceAmount else mSourceAmount!!.multiply(mExchangeRate)
            mDestAmount = round(mDestAmount, mDestCurrency!!.digits)
            mDestAmountText.postValue(
                String.format(
                    Locale.getDefault(),
                    "%." + mDestCurrency!!.digits + "f",
                    mDestAmount!!.abs().toFloat()
                )
            )
            mDestAmountLiveData.postValue(mDestAmount)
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
                    1.0
                }
            }
        }
        if (abs(amount - mDestAmount!!.abs().toDouble()) > 1e-6) {
            mDestAmount = BigDecimal.valueOf(amount)
            if (mSourceAmount!! < BigDecimal.ZERO) {
                mDestAmount = mDestAmount!!.negate()
            }
            //            mDestAmountText.postValue(String.format(Locale.getDefault(), "%." + mDestCurrency.getDigits() +"f", mDestAmount.abs().floatValue()));
            mDestAmountLiveData.postValue(mDestAmount)
            mExchangeRate =
                if (mRevertRate) if (mDestAmount!!.compareTo(BigDecimal.ZERO) != 0) mSourceAmount!!.divide(
                    mDestAmount,
                    MathContext.DECIMAL128
                ) else mSourceAmount else mDestAmount!!.divide(
                    mSourceAmount,
                    MathContext.DECIMAL128
                ).abs()
            mExchangeRate = round(mExchangeRate, mDestCurrency!!.digits * 2)
            mExchangeRateText.postValue(
                String.format(
                    Locale.getDefault(),
                    "%." + mDestCurrency!!.digits * 2 + "f",
                    mExchangeRate!!.toFloat()
                )
            )
        }
    }

    fun sourceCurrencyTitle(): LiveData<String> {
        return mSourceCurrencyTitle
    }

    fun destCurrencyTitle(): LiveData<String> {
        return mDestCurrencyTitle
    }

    fun sourceAmountText(): LiveData<String> {
        return mSourceAmountText
    }

    fun sourceCode(): LiveData<String> {
        return mSourceCode
    }

    fun currencyCode(): LiveData<String> {
        return mCurrencyCode
    }

    fun rateText(): LiveData<String> {
        return mExchangeRateText
    }

    fun rateCode(): LiveData<String> {
        return mExchangeCode
    }

    fun destAmount(): LiveData<BigDecimal?> {
        return mDestAmountLiveData
    }

    fun destAmountText(): LiveData<String> {
        return mDestAmountText
    }

    fun destCode(): LiveData<String> {
        return mDestCode
    }

    fun round(value: BigDecimal?, decimalPoints: Int): BigDecimal {
        val scaled = value!!.scaleByPowerOfTen(decimalPoints).toLong()
        return BigDecimal.valueOf(scaled).scaleByPowerOfTen(-decimalPoints).stripTrailingZeros()
    }
}
