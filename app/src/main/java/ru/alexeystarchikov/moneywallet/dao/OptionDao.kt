package ru.alexeystarchikov.moneywallet.dao

import androidx.room.*
import ru.alexeystarchikov.moneywallet.models.Option

@Dao
abstract class OptionDao {
    @get:Query("SELECT * FROM Option")
    abstract val all: List<Option>

    fun add(option: Option): Int {
        option.id = lastOptionId() + 1
        addOption(option)
        return option.id
    }

    @Query("SELECT OptionID from Option ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastOptionId(): Int

    @Insert
    protected abstract fun addOption(option: Option)

    @Update
    abstract fun update(option: Option)

    @Delete
    abstract fun remove(option: Option)

    @Query("SELECT * FROM Option WHERE Name=:name LIMIT 1")
    abstract fun find(name: String): Option?
}
