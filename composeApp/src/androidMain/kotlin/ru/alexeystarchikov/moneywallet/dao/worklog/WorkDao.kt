package ru.alexeystarchikov.moneywallet.dao.worklog

import androidx.paging.DataSource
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
    fun add(item: Work)

    @Update
    fun update(item: Work)

    @Delete
    fun remove(item: Work)

    @Query("SELECT * FROM Work WHERE Status!=0 AND Name=:name ORDER BY StartDate DESC LIMIT 1")
    fun lastTaskWork(name: String): Flow<Work?>

    @Query("SELECT * FROM Work WHERE Status!=0 AND Name=:name ORDER BY StartDate DESC LIMIT 1")
    fun lastTaskWorkSingle(name: String): Work?

    @TypeConverters(DateTypeConverter::class)
    @Query("SELECT StartDate FROM Work WHERE Name=:name AND Status<>0 ORDER BY StartDate DESC LIMIT 1")
    fun getLastRun(name: String): LocalDateTime?

    @Query("SELECT * FROM Work WHERE Status!=0 AND Name=:name ORDER BY StartDate DESC")
    fun getWorkLog(name: String): DataSource.Factory<Int, Work>
}
