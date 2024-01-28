package ru.alexeystarchikov.moneywallet.dao.worklog

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.worklog.Worklog
import java.util.*

@Dao
interface WorklogDao {
    @Insert
    fun add(item: Worklog)

    @Update
    fun update(item: Worklog)

    @Delete
    fun remove(item: Worklog)

    @get:Query("SELECT * FROM Worklog")
    val all: Flow<List<Worklog>>

    @Query("SELECT * FROM Worklog WHERE parentId=:parent")
    fun get(parent: UUID): Flow<List<Worklog>>

    @Query("DELETE FROM Worklog WHERE parentId=:parent")
    fun removeChildren(parent: UUID)
}
