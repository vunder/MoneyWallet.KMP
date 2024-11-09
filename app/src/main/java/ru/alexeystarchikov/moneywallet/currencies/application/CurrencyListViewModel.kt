package ru.alexeystarchikov.moneywallet.currencies.application

import android.util.Log
import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyModel
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateEvent
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.toDate
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfoRepository
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.text.SimpleDateFormat
import java.util.UUID
import javax.inject.Inject
import kotlin.math.max

@Stable
@HiltViewModel
class CurrencyListViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val currencyInfoRepository: CurrencyInfoRepository,
    private val dashboardStorage: DashboardTotalsStorage
) : ViewModel() {
    private val _localChangesFlow = MutableStateFlow(0)

    val currencies = combine(
        database.currencyDao.observeAll(),
        database.currencyRateDao.all(),
        _localChangesFlow
    ) { currencies, allRates, _ ->
        Log.d("viewmodel", "CurrencyListViewModel.combine_currencies")
        currencies
            .map { c ->
                val r = allRates.filter { it.parentCurrencyId == c.id }
                    .maxByOrNull { it.date ?: currentLocalDateTime() }

                val format = "%.${max(c.digits, 1) * 2}f"
                val rateText = r?.rate?.let {
                    String.format(
//                            Locale.getDefault(),
                        format,
                        it
                    )
                } ?: "-"

                val dateText = r?.date?.let {
                    SimpleDateFormat.getDateInstance().format(it.toDate())
                } ?: "-"

                CurrencyModel(
                    c.id,
                    c.name,
                    c.isoCode,
                    c.suffix ?: "",
                    c.isMain,
                    rateText,
                    dateText
                )
            }
            .toPersistentList()
    }.stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    private val _rateUpdateEventFlow = MutableStateFlow<RateUpdateEvent>(RateUpdateEvent.None)
    val rateUpdateEvent
        get() = _rateUpdateEventFlow.asStateFlow()

    private val _currenciesUpdateEventFlow = MutableStateFlow<RateUpdateEvent>(RateUpdateEvent.None)
    val currenciesUpdateEventFlow
        get() = _currenciesUpdateEventFlow.asStateFlow()

    val mainCurrency
        get() = database.currencyRepo.mainCurrency

    fun getAccountsWithCurrency(currencyId: UUID) =
        database.accountDao.getAccountsWithCurrency(currencyId).map { it.name }

    fun refreshCurrencyRate(currency: CurrencyModel) {
        viewModelScope.launch {
            val main = database.currencyRepo.mainCurrency.first()
            val latestRates = database.currencyRateDao.latestRates().first()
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
                .collect { rateInfo ->
                    if (rateInfo == null || rateInfo.code.isBlank()) {
                        _rateUpdateEventFlow.update { RateUpdateEvent.NotFound(currency.isoCode) }
                    } else {
                        val currentCalendar = Instant.fromEpochMilliseconds(rateInfo.updateTime)
                            .toLocalDateTime(TimeZone.currentSystemDefault())

                        val lastUpdateDate =
                            latestRates.firstOrNull { it.parentCurrencyId == currency.id }?.date

                        if (lastUpdateDate != null && lastUpdateDate < currentCalendar) {
                            val rate = CurrencyRate(
                                date = currentCalendar,
                                rate = rateInfo.rate,
                                parentCurrencyId = currency.id
                            )
                            database.currencyRateDao.add(rate)
                            GlobalBus.post(DataChangeNotification("CurrencyRate", rate))
                            _rateUpdateEventFlow.update { RateUpdateEvent.Updated() }
                            dashboardStorage.reset()
                        }
                    }
                }
        }
    }

    fun setAsPrimary(currencyId: UUID) {
        viewModelScope.launch {
            val currency = database.currencyDao[currencyId]!!
            val allCurrencies = database.currencyDao.observeAll().first()
                .filter { !it.isMain && it.id != currency.id }
            val mainCurrency = database.currencyRepo.mainCurrency.first()
            database.runInTransaction {
                //New rate for old currency
                val currencyRate = database.currencyRateDao.getRateForCurrency(currency.id)
                var rate = CurrencyRate(
                    currentLocalDateTime(),
                    1.0 / currencyRate,
                    mainCurrency
                )
                database.currencyRateDao.removeRates(mainCurrency.id)
                database.currencyRateDao.add(rate)
                //Adding new rates for all other currencies
                for (c in allCurrencies) {
                    rate = CurrencyRate(
                        currentLocalDateTime(),
                        database.currencyRateDao.getRateForCurrency(c.id) / currencyRate,
                        c
                    )
                    database.currencyRateDao.removeRates(c.id)
                    database.currencyRateDao.add(rate)
                }
                //New rate for new main currency
                rate = CurrencyRate(
                    currentLocalDateTime(),
                    1.0,
                    currency
                )
                database.currencyRateDao.removeRates(currency.id)
                database.currencyRateDao.add(rate)
                mainCurrency.isMain = false
                database.currencyDao.update(mainCurrency)
                currency.isMain = true
                database.currencyDao.update(currency)
            }

            dashboardStorage.reset()
        }
    }

    fun deleteCurrency(currencyId: UUID) {
        val currency = database.currencyDao[currencyId]!!
        database.currencyRateDao.removeRates(currency.id)
        database.currencyDao.remove(currency)
        viewModelScope.launch {
            dashboardStorage.reset()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun refreshCurrencies() {
        viewModelScope.launch {
            val main = mainCurrency.first()
            val latestRates = database.currencyRateDao.latestRates().first()
            val list = database.currencyRepo.observeAll.first().filter { !it.isMain }
            var updated = 0
            flowOf(*list.toTypedArray())
//                    .filter {
//                        val currencyRate = mDatabase.currencyRateDao.getLatestCurrencyRate(it.id)
//                        if (currencyRate!!.date != null) {
//                            val calendar = Calendar.getInstance(Locale.getDefault())
//                            calendar.time = currencyRate.date!!
//                            return@filter calendar < today
//                        }
//                        false
//                    }
                .map { it.isoCode }
                .flatMapMerge { currencyInfoRepository.getCurrencyRate(it, main.isoCode) }
                .filterNotNull()
                .catch { error ->
                    _currenciesUpdateEventFlow.update { RateUpdateEvent.Error(error.message ?: "") }
                }
                .onStart { _currenciesUpdateEventFlow.update { RateUpdateEvent.GettingValue } }
                .onCompletion {
                    _currenciesUpdateEventFlow.update { RateUpdateEvent.Updated(updated) }
                    if (updated > 0)
                        dashboardStorage.reset()
                }
                .collect { rateInfo ->
                    list.firstOrNull { it.isoCode == rateInfo.code }?.let { currency ->
                        val lastUpdateDate =
                            latestRates.firstOrNull { it.parentCurrencyId == currency.id }?.date
                        if (lastUpdateDate != null && lastUpdateDate < currentLocalDateTime()) {
                            ++updated
                            val calendar = Instant.fromEpochMilliseconds(rateInfo.updateTime)
                                .toLocalDateTime(TimeZone.currentSystemDefault())
                            val rate = CurrencyRate(
                                calendar,
                                rateInfo.rate,
                                currency
                            )
                            database.currencyRateDao.add(rate)
                            GlobalBus.post(DataChangeNotification("CurrencyRate", rate))
                        }
                    }
                }
        }
    }

    fun resetDashboard() = viewModelScope.launch {
        dashboardStorage.reset()
    }
}
