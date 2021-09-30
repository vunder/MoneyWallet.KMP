package ru.alexeystarchikov.moneywallet.dao

import androidx.room.*
import ru.alexeystarchikov.moneywallet.models.Option
import java.util.*

@Dao
abstract class OptionDao {
    @get:Query("SELECT * FROM Option")
    abstract val all: List<Option>

    fun add(option: Option): UUID {
        option.id = UUID.randomUUID()
        addOption(option)
        return option.id
    }

    @Insert
    protected abstract fun addOption(option: Option)

    @Update
    abstract fun update(option: Option)

    @Delete
    abstract fun remove(option: Option)

    @Query("SELECT * FROM Option WHERE Name=:name LIMIT 1")
    abstract fun find(name: String): Option?
}
