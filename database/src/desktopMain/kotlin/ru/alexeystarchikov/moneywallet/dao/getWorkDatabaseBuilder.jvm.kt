package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import ru.alexeystarchikov.moneywallet.application.getBaseDir
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import java.io.File
import kotlinx.io.files.Path

fun getWorkDatabaseBuilder(databaseName: String): RoomDatabase.Builder<WorkDatabase> {
    val dbFile = File(Path(getBaseDir(), "databases", databaseName).toString())
    return Room.databaseBuilder<WorkDatabase>(
        name = dbFile.absolutePath
    )
}
