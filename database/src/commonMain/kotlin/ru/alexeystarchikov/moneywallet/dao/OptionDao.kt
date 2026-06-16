package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.Option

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
