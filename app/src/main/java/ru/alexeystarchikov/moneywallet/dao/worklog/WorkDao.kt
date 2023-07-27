package ru.alexeystarchikov.moneywallet.dao.worklog

import androidx.paging.DataSource
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import java.util.*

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
    fun getLastRun(name: String): Date?

    @Query("SELECT * FROM Work WHERE Status!=0 AND Name=:name ORDER BY StartDate DESC")
    fun getWorkLog(name: String): DataSource.Factory<Int, Work>
}
