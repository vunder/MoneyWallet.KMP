package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Query
import java.util.*

@Dao
interface IdReferenceDao {
    @Query("SELECT SyncId FROM IdReference WHERE TableName=:tableName AND Id=:id")
    fun get(tableName: String, id: Int): UUID?

//    @Query("SELECT SyncId FROM IdReference WHERE TableName=:tableName AND Id IN (:ids)")
//    fun get(tableName: String, ids: List<Int>): List<UUID?>
}
