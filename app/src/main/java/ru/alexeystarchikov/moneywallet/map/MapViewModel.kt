package ru.alexeystarchikov.moneywallet.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.sqlite.db.SimpleSQLiteQuery
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import javax.inject.Inject

@HiltViewModel
class MapViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase
) : ViewModel() {
    private val mViewMode = MutableStateFlow(0)

    fun mode() = mViewMode.asStateFlow()

    fun get(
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
                INNER JOIN Account ON AccountAccountID=AccountID
                INNER JOIN TransactionLocation ON ParentTransactionTransactionID=TransactionID
                WHERE
                    TransactionLocation.Latitude>=?
                    AND TransactionLocation.Latitude<=?
                    AND TransactionLocation.Longitude>=?
                    AND TransactionLocation.Longitude<=?
                """.trimIndent()
        return mDatabase.transactionDao
            .getList(
                SimpleSQLiteQuery(
                    query,
                    arrayOf(bottomRightLat, topLeftLat, bottomRightLon, topLeftLon),
                )
            ).combine(mDatabase.accountRepo.allWithCurrency) { list, accounts ->
                val map = accounts.associate { it.account.id to it.currency }
                return@combine list.map {
                    TransactionInfo(it.transaction, map[it.transaction.accountId]!!, it.location)
                }
            }
    }

    fun viewMarkers() =
        viewModelScope.launch { mViewMode.emit(0) }

    fun viewHeatmap() =
        viewModelScope.launch { mViewMode.emit(1) }
}