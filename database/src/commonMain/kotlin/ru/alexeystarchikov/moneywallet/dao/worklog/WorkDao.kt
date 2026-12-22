package ru.alexeystarchikov.moneywallet.dao.worklog

import androidx.paging.PagingSource
import androidx.room3.ColumnTypeConverters
import androidx.room3.Dao
import androidx.room3.DaoReturnTypeConverters
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import androidx.room3.paging.PagingSourceDaoReturnTypeConverter
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.worklog.Work

@Dao
@DaoReturnTypeConverters(PagingSourceDaoReturnTypeConverter::class)
interface WorkDao {
    @Insert
    suspend fun add(item: Work)

    @Update
    suspend fun update(item: Work)

    @Delete
    suspend fun remove(item: Work)

    @Query("SELECT * FROM Work WHERE Status!=0 AND Name=:name ORDER BY StartDate DESC LIMIT 1")
    fun lastTaskWork(name: String): Flow<Work?>

    @Query("SELECT * FROM Work WHERE Status!=0 AND Name=:name ORDER BY StartDate DESC LIMIT 1")
    suspend fun lastTaskWorkSingle(name: String): Work?

    @Query("SELECT * FROM Work WHERE Status=1 AND Name=:name ORDER BY StartDate DESC LIMIT 1")
    fun lastSuccessfulTaskWork(name: String): Flow<Work?>

    @ColumnTypeConverters(DateTypeConverter::class)
    @Query("SELECT StartDate FROM Work WHERE Name=:name AND Status<>0 ORDER BY StartDate DESC LIMIT 1")
    suspend fun getLastRun(name: String): LocalDateTime?

    @Query("SELECT * FROM Work WHERE Status!=0 AND Name=:name ORDER BY StartDate DESC")
    fun getWorkLog(name: String): PagingSource<Int, Work>
}
