package ru.alexeystarchikov.moneywallet.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.sqlite.db.SimpleSQLiteQuery
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Currency
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MapViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase
) : ViewModel() {
    private val mViewMode = MutableStateFlow(MapMode.Markers)
    private val mBoundariesFlow = MutableSharedFlow<GeoBounds>(
        replay = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    val mode = mViewMode.asStateFlow()
    val data = mBoundariesFlow
        .distinctUntilChanged()
        .flatMapLatest {
            getTransactions(
                it.northEast.lat,
                it.northEast.lon,
                it.southWest.lat,
                it.southWest.lon
            )
        }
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
                    *
                FROM `Transaction`
                INNER JOIN TransactionLocation ON ParentTransactionTransactionID=TransactionID
                WHERE
                    TransactionLocation.Latitude>=?
                    AND TransactionLocation.Latitude<=?
                    AND TransactionLocation.Longitude>=?
                    AND TransactionLocation.Longitude<=?
                """.trimIndent()
        return combine(
            mDatabase.transactionDao
                .getList(
                    SimpleSQLiteQuery(
                        query,
                        arrayOf(bottomRightLat, topLeftLat, bottomRightLon, topLeftLon),
                    )
                ),
            mDatabase.accountRepo.all,
            mDatabase.currencyRepo.observeAll.map { list -> list.associateBy { it.id } }
        ) { transactions, accounts, currencies ->
            val map = accounts.associate { it.id to currencies[it.currencyId] }
            transactions.map {
                TransactionInfo(
                    it.transaction,
                    map[it.transaction.accountId] ?: Currency.UNKNOWN,
                    it.location
                )
            }
        }
    }

    fun setBounds(bounds: GeoBounds) =
        viewModelScope.launch { mBoundariesFlow.emit(bounds) }

    fun viewMarkers() =
        viewModelScope.launch { mViewMode.emit(MapMode.Markers) }

    fun viewHeatmap() =
        viewModelScope.launch { mViewMode.emit(MapMode.Heatmap) }
}
