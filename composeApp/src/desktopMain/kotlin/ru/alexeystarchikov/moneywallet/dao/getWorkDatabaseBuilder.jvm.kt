package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import java.io.File

fun getWorkDatabaseBuilder(databaseName: String): RoomDatabase.Builder<WorkDatabase> {
    val databasesDir = File(System.getProperty("user.dir"), "databases")
    val dbFile = File(databasesDir, databaseName)
    return Room.databaseBuilder<WorkDatabase>(
        name = dbFile.absolutePath
    )
}
