package ru.alexeystarchikov.moneywallet.dao.worklog

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.worklog.Worklog
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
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
    fun get(parent: Uuid): Flow<List<Worklog>>

    @Query("DELETE FROM Worklog WHERE parentId=:parent")
    fun removeChildren(parent: Uuid)
}
