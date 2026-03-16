package ru.alexeystarchikov.moneywallet.map.application

import androidx.compose.runtime.Stable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.IO
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.map.domain.GeoBounds
import ru.alexeystarchikov.moneywallet.map.domain.MapMode
import ru.alexeystarchikov.moneywallet.map.domain.TransactionInfo
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.toImmutableList
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.LocationData
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.convert
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.toLocationData

@OptIn(ExperimentalCoroutinesApi::class, FormatStringsInDatetimeFormats::class, FlowPreview::class)
@Stable
class MapViewModel(
    private val database: IMoneyWalletDatabase,
    private val locationObserver: LocationObserver,
    private val savedStateHandle: SavedStateHandle,
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val platform: Platform
) : ViewModel() {
    private val _locationData =
        savedStateHandle.getStateFlow("location-data", LocationData.NoLocation.convert())
    private val _canTrackLocation = savedStateHandle.getStateFlow("can-track-location", false)
    private val _requireLocation = savedStateHandle.getStateFlow("require-location", true)
    private val _dateFormatFlow = preferenceAccessor.dateFormatFlow.map { fmt ->
        LocalDateTime.Format { byUnicodePattern(fmt) }
    }

    val location = _locationData
        .map { it.toLocationData() }
        .mapNotNull { it as? LocationData.Value }
        .map { it.lat to it.lon }

    fun gotLocation() = savedStateHandle.set("require-location", false)

    fun setCanTrackLocation(value: Boolean) {
        savedStateHandle["can-track-location"] = value
        if (!value)
            savedStateHandle["location-data"] = LocationData.NoLocation.convert()
    }

    private val mViewMode = MutableStateFlow(MapMode.Markers)
    private val mBoundariesFlow = MutableSharedFlow<GeoBounds>(
        replay = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    val mode = mViewMode.asStateFlow()
    val data = mBoundariesFlow
        .debounce(500)
        .distinctUntilChanged()
        .onEach { Log.d("", "mBoundariesFlow=$it") }
        .flatMapLatest {
            getTransactions(
                it.northEast.lat,
                it.northEast.lon,
                it.southWest.lat,
                it.southWest.lon
            )
        }
        .map { it.toImmutableList() }
        .shareIn(CoroutineScope(Dispatchers.IO), SharingStarted.Lazily, 1)

    private fun getTransactions(
        topLeftLat: Double,
        topLeftLon: Double,
        bottomRightLat: Double,
        bottomRightLon: Double
    ): Flow<List<TransactionInfo>> {
        val query =
            """
                SELECT
                    `Transaction`.TransactionId, `Transaction`.Date, `Transaction`.AccountAccountID, `Transaction`.Amount, TransactionLocation.Latitude, TransactionLocation.Longitude
                FROM `Transaction`
                INNER JOIN TransactionLocation ON ParentTransactionTransactionID=TransactionID
                WHERE
                    TransactionLocation.Latitude>=?
                    AND TransactionLocation.Latitude<=?
                    AND TransactionLocation.Longitude>=?
                    AND TransactionLocation.Longitude<=?
                """.trimIndent()
        return combine(
            database.accountRepo.all,
            database.currencyRepo.observeAll.map { list -> list.associateBy { it.id } },
            _dateFormatFlow,
            preferenceAccessor.preserveDecimalsFlow
        ) { accounts, currencies, dateFormat, preserveDecimals ->
            val transactions = mutableListOf<TransactionInfo>()
            val accountCurrencyMap =
                accounts.associate { it.id to currencies[it.currencyId] }
            database.statement(query) {
                bindDouble(1, bottomRightLat)
                bindDouble(2, topLeftLat)
                bindDouble(3, bottomRightLon)
                bindDouble(4, topLeftLon)

                while (step()) {
                    val transactionId = getText(0).toUUID()
                    val date = DateTypeConverter.toDate(getText(1))!!
                    val accountId = getText(2).toUUID()
                    val amount = BigDecimalTypeConverter.toNullableBigDecimal(getDouble(3))
                    val latitude = getDouble(4)
                    val longitude = getDouble(5)
                    val info = TransactionInfo(
                        transactionId,
                        dateFormat.format(date),
                        amount.formatWith(
                            platform,
                            accountCurrencyMap[accountId] ?: Currency.UNKNOWN,
                            preserveDecimals
                        ),
                        latitude,
                        longitude
                    )
                    transactions.add(info)
                }
            }
            Log.d("MapViewModel", "points for map ${transactions.size}")
            transactions
        }
    }

    fun setBounds(bounds: GeoBounds) =
        viewModelScope.launch { mBoundariesFlow.emit(bounds) }

    fun viewMarkers() =
        mViewMode.update { MapMode.Markers }

    fun viewHeatmap() =
        mViewMode.update { MapMode.Heatmap }

    init {
        viewModelScope.launch {
            combine(_canTrackLocation, _requireLocation) { p1, p2 -> p1 && p2 }
                .flatMapLatest { if (it) locationObserver.locations else flowOf(null) }
                .filterNotNull()
                .collect {
                    savedStateHandle["location-data"] = LocationData.from(it).convert()
                }
        }
    }
}
