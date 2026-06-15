package ru.alexeystarchikov.moneywallet.dao.worklog

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.worklog.Worklog
import kotlin.uuid.Uuid

@Dao
interface WorklogDao {
    @Insert
    suspend fun add(item: Worklog)

    @Update
    suspend fun update(item: Worklog)

    @Delete
    suspend fun remove(item: Worklog)

    @get:Query("SELECT * FROM Worklog")
    val all: Flow<List<Worklog>>

    @Query("SELECT * FROM Worklog WHERE parentId=:parent")
    fun get(parent: Uuid): Flow<List<Worklog>>

    @Query("DELETE FROM Worklog WHERE parentId=:parent")
    suspend fun removeChildren(parent: Uuid)
}
