package ru.alexeystarchikov.moneywallet.dao

import androidx.room.*
import ru.alexeystarchikov.moneywallet.models.Option

@Dao
interface OptionDao {
    @get:Query("SELECT * FROM Option")
    val all: List<Option>

    @Insert
    fun add(option: Option?): Long

    @Update
    fun update(option: Option)

    @Delete
    fun remove(option: Option)

    @Query("SELECT * FROM Option WHERE Name=:name LIMIT 1")
    fun find(name: String): Option?
}
