package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.RawQuery
import androidx.room.RoomRawQuery

@Dao
abstract class ServiceDao {
    suspend fun vacuum() = exec(RoomRawQuery("VACUUM;"))
    suspend fun getUserVersion() = exec(RoomRawQuery("pragma user_version;"))

    @RawQuery
    internal abstract suspend fun exec(query: RoomRawQuery): Int
}