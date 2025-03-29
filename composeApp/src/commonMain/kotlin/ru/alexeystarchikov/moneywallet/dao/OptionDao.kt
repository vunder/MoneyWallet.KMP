package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Option
import kotlin.uuid.Uuid

@Dao
interface OptionDao {
    @get:Query("SELECT * FROM Option")
    val all: Flow<List<Option>>

    @Insert
    suspend fun addOption(option: Option)

    @Update
    suspend fun update(option: Option)

    @Delete
    suspend fun remove(option: Option)

    @Query("SELECT * FROM Option WHERE Name=:name LIMIT 1")
    suspend fun find(name: String): Option?

    @Query("DELETE FROM Option")
    suspend fun clean()
}
