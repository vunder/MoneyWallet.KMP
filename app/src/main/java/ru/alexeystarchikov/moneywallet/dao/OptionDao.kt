package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.benasher44.uuid.Uuid
import ru.alexeystarchikov.moneywallet.models.Option

@Dao
abstract class OptionDao {
    @get:Query("SELECT * FROM Option")
    abstract val all: List<Option>

    fun add(option: Option) {
        option.id = Uuid.randomUUID()
        addOption(option)
    }

    @Insert
    protected abstract fun addOption(option: Option)

    @Update
    abstract fun update(option: Option)

    @Delete
    abstract fun remove(option: Option)

    @Query("SELECT * FROM Option WHERE Name=:name LIMIT 1")
    abstract fun find(name: String): Option?

    @Query("DELETE FROM Option")
    abstract fun clean()
}
