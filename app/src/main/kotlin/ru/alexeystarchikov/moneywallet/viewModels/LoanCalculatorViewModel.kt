package ru.alexeystarchikov.moneywallet.viewModels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.preference.PreferenceManager
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject
import kotlin.math.pow

class LoanCalculatorViewModel @Inject internal constructor(private val database: MoneyWalletDatabase, application: Application) : AndroidViewModel(application) {
    inner class LoanData internal constructor(var Period: Int, var Date: Date, var Percents: Double, var AmountLeft: Double, var Balance: Double, var Amount: Double)

    private var amount = 0.0
    private var percent = 0.0
    private var months = 0
    var payment = 0.0
        private set
    var price = 0.0
        private set
    private val chartData: MutableList<LoanData> = ArrayList()

    private val paymentLiveData = MutableLiveData<String>()
    private val priceLiveData = MutableLiveData<String>()
    private val chartLiveData = MutableLiveData<List<LoanData>>()

    private val mainCurrency by lazy {
        val currency = database.currencyDao.mainCurrency
        val preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getApplication<App>()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
        currency?.setPreserveDecimals(preserveDecimals)
        currency
    }

    fun setLoadAmount(value: Double) {
        amount = value
        calculate()
    }

    fun setYearlyPercent(value: Double) {
        percent = value
        calculate()
    }

    fun setMonths(value: Int) {
        months = value
        calculate()
    }

    fun payment(): LiveData<String> {
        return paymentLiveData
    }

    fun price(): LiveData<String> {
        return priceLiveData
    }

    fun getChartData(): List<LoanData> {
        return chartData
    }

    fun chartData(): LiveData<List<LoanData>> {
        return chartLiveData
    }

    private fun calculate() {
        payment = 0.0
        price = 0.0
        chartData.clear()
        if (months > 0 && percent > 0) {
            val percentPerMonth = percent / 100.0 / 12.0
            val power = (1 + percentPerMonth).pow(months.toDouble())
            payment = amount * (percentPerMonth + percentPerMonth / (power - 1))
            price = months * payment - amount
            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.add(Calendar.DATE, calendar[Calendar.DAY_OF_MONTH] - 1)
            var left = amount
            for (i in 0 until months) {
                val balance = (months - i - 1) * payment
                val amount = (i + 1) * payment
                val percent = left * percent / 100.0 / 12.0
                chartData.add(LoanData(i, calendar.time, percent, left, balance, amount))
                calendar.add(Calendar.DATE, 1)
                left = left + percent - payment
            }
        }
        paymentLiveData.postValue(mainCurrency?.amountToText(BigDecimal(payment)))
        priceLiveData.postValue(mainCurrency?.amountToText(BigDecimal(price)))
        chartLiveData.postValue(chartData)
    }
}
