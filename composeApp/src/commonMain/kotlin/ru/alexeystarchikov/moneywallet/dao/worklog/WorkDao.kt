package ru.alexeystarchikov.moneywallet.dao.worklog

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.TypeConverters
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.worklog.Work

@Dao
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

    @TypeConverters(DateTypeConverter::class)
    @Query("SELECT StartDate FROM Work WHERE Name=:name AND Status<>0 ORDER BY StartDate DESC LIMIT 1")
    suspend fun getLastRun(name: String): LocalDateTime?

    @Query("SELECT * FROM Work WHERE Status!=0 AND Name=:name ORDER BY StartDate DESC")
    fun getWorkLog(name: String): PagingSource<Int, Work>
}
