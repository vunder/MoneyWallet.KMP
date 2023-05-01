package ru.alexeystarchikov.moneywallet.map

import androidx.lifecycle.ViewModel
import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionWithLocation
import ru.alexeystarchikov.moneywallet.models.Transaction
import javax.inject.Inject

@HiltViewModel
class MapViewModel @Inject constructor(
    private val mDatabase: MoneyWalletDatabase
) : ViewModel() {
    fun get(
        topLeftLat: Double,
        topLeftLon: Double,
        bottomRightLat: Double,
        bottomRightLon: Double
    ): Flow<List<TransactionWithLocation>> {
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
        return mDatabase.transactionDao.getList(
            SimpleSQLiteQuery(
                query,
                arrayOf(bottomRightLat, topLeftLat, bottomRightLon, topLeftLon),
            )
        )
    }
}