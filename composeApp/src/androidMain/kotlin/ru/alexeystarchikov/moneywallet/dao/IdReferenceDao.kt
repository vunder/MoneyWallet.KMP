package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Query
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Dao
interface IdReferenceDao {
    @Query("SELECT SyncId FROM IdReference WHERE TableName=:tableName AND Id=:id")
    fun get(tableName: String, id: Int): Uuid?

//    @Query("SELECT SyncId FROM IdReference WHERE TableName=:tableName AND Id IN (:ids)")
//    fun get(tableName: String, ids: List<Int>): List<Uuid?>
}
