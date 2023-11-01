package ru.alexeystarchikov.moneywallet.currencies

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import javax.inject.Inject

@HiltViewModel
class CurrencyViewModel @Inject constructor(
    private val database: MoneyWalletDatabase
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
        _rateFlow.update { 3.2214 }
    }
}