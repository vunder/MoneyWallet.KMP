package ru.alexeystarchikov.moneywallet.currencies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CurrencyWithRate
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class CurrencyListViewModel @Inject constructor(
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private val _localChangesFlow = MutableStateFlow(0)
    val currencies
        get() = combine(
            database.currencyDao.observeAll(),
            database.currencyRateDao.all(),
            _localChangesFlow
        ) { currencies, allRates, _ ->
            currencies
                .map { c ->
                    val r = allRates.filter { it.parentCurrencyId == c.id }
                        .maxByOrNull { it.date ?: Date() }
                    CurrencyWithRate().apply {
                        currency = c
                        rate = r
                    }
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
