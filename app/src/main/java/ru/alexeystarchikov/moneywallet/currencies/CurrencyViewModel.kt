package ru.alexeystarchikov.moneywallet.currencies

import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfoRepository
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

@HiltViewModel
class CurrencyViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val currencyInfoRepository: CurrencyInfoRepository
) : ViewModel() {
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

    private val _rateFlow = MutableStateFlow(1.0)
    val rate
        get() = _rateFlow.asStateFlow()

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

    fun setRate(value: Double) =
        _rateFlow.update { value }

    fun refreshRate() {
        viewModelScope.launch {
            val main = database.currencyRepo.mainCurrency.first()
//            val snackBar = Snackbar.make(
//                requireView(),
//                R.string.currency_refreshing_rate,
//                Snackbar.LENGTH_INDEFINITE
//            )
            currencyInfoRepository.getCurrencyRate(_isoCodeFlow.value, main.isoCode)
                .catch {
                    CrashesHelper.logError(it, "CurrencyViewModel.refreshRate")
//                    withContext(Dispatchers.Main) {
//                        Toast.makeText(
//                            context,
//                            "Error while getting currency rate",
//                            Toast.LENGTH_LONG
//                        ).show()
//                    }
                }
//                .onStart { snackBar.show() }
//                .onCompletion { snackBar.dismiss() }
                .collect { rateInfo ->
                    val multiplier = 10.0.pow(max(_digitsFlow.value, 1) * 2)
                    withContext(Dispatchers.Main) {
                        if (rateInfo == null || rateInfo.code.isBlank()) {
//                            Toast.makeText(
//                                context,
//                                "Rate for ${mCurrency!!.isoCode} not found",
//                                Toast.LENGTH_LONG
//                            ).show()
                        } else {
                            _rateFlow.update { (rateInfo.rate * multiplier).roundToInt() / multiplier }
                        }
                    }
                }
        }
    }
}