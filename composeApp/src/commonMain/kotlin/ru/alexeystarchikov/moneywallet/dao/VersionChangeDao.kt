package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Query
import ru.alexeystarchikov.moneywallet.models.VersionChange

@Dao
interface VersionChangeDao {
    @Query("SELECT * FROM VersionChange ORDER BY VersionMajor, VersionMinor, ChangeType")
    suspend fun getAll(): List<VersionChange>
}
