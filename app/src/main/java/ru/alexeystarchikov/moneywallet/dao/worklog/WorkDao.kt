package ru.alexeystarchikov.moneywallet.dao.worklog

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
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

    @get:Transaction
    @get:Query("SELECT * FROM Work ORDER BY StartDate DESC")
    val all: Flow<List<Work>>

    @TypeConverters(DateTypeConverter::class)
    @Query("SELECT StartDate FROM Work WHERE Name=:name AND Status<>0 ORDER BY StartDate DESC LIMIT 1")
    fun getLastRun(name: String): Date?
}
