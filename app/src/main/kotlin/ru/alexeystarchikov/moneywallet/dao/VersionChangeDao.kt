package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Query
import ru.alexeystarchikov.moneywallet.models.VersionChange

@Dao
interface VersionChangeDao {
    @get:Query("SELECT * FROM VersionChange ORDER BY VersionMajor, VersionMinor, ChangeType")
    val all: List<VersionChange>
}
