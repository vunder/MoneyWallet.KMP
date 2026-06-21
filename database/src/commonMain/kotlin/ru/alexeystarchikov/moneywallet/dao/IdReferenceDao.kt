package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Dao
import androidx.room3.Query
import ru.alexeystarchikov.moneywallet.models.IdReference

@Dao
interface IdReferenceDao {
    @Query("SELECT SyncId FROM IdReference WHERE TableName=:tableName AND Id=:id")
    suspend fun get(tableName: String, id: Int): String?

    @Query("SELECT * FROM IdReference WHERE TableName=:tableName AND Id IN (:ids)")
    suspend fun getReferences(tableName: String, ids: List<Int>): List<IdReference>

//    @Query("SELECT SyncId FROM IdReference WHERE TableName=:tableName AND Id IN (:ids)")
//    fun get(tableName: String, ids: List<Int>): List<Uuid?>
}
