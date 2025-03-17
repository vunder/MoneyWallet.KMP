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
abstract class OptionDao {
    @get:Query("SELECT * FROM Option")
    abstract val all: Flow<List<Option>>

    suspend fun add(option: Option) {
        option.id = Uuid.new()
        addOption(option)
    }

    @Insert
    protected abstract suspend fun addOption(option: Option)

    @Update
    abstract suspend fun update(option: Option)

    @Delete
    abstract suspend fun remove(option: Option)

    @Query("SELECT * FROM Option WHERE Name=:name LIMIT 1")
    abstract suspend fun find(name: String): Option?

    @Query("DELETE FROM Option")
    abstract suspend fun clean()
}
