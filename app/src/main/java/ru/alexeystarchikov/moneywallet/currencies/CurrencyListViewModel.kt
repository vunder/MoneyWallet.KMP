package ru.alexeystarchikov.moneywallet.currencies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateEvent
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CurrencyWithRate
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfoRepository
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class CurrencyListViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val currencyInfoRepository: CurrencyInfoRepository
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
        }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _rateUpdateEventFlow = MutableStateFlow<RateUpdateEvent>(RateUpdateEvent.None)
    val rateUpdateEvent
        get() = _rateUpdateEventFlow.asStateFlow()

    fun refreshCurrencyRate(currency: Currency) {
        viewModelScope.launch {
            val main = database.currencyRepo.mainCurrency.first()
            currencyInfoRepository.getCurrencyRate(currency.isoCode, main.isoCode)
                .catch { error ->
                    if (error !is CancellationException) {
                        CrashesHelper.logError(
                            error,
                            "CurrencyListViewModel.currency_item_menu_refresh_rate"
                        )
                    }
                    _rateUpdateEventFlow.update { RateUpdateEvent.Error(error.message ?: "") }
                }
                .onStart { _rateUpdateEventFlow.update { RateUpdateEvent.GettingValue } }
                .collect {
                    if (it == null || it.code.isBlank()) {
                        _rateUpdateEventFlow.update { RateUpdateEvent.NotFound(currency.isoCode) }
                    } else {
                        val currentCalendar = Calendar.getInstance(Locale.getDefault())
                            .apply { timeInMillis = it.updateTime }
                        val rate = CurrencyRate(currentCalendar.time, it.rate, currency)
                        database.currencyRateDao.add(rate)
                        GlobalBus.post(DataChangeNotification("CurrencyRate", rate))
                        _rateUpdateEventFlow.update { RateUpdateEvent.Updated }
                    }
                }
        }
    }
}
