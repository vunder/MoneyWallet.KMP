package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import ru.alexeystarchikov.moneywallet.application.IOSFileManager
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase

fun getWorkDatabaseBuilder(databaseName: String): RoomDatabase.Builder<WorkDatabase> {
    val dbFile = IOSFileManager().getDatabasePath(databaseName).toString()
    return Room.databaseBuilder<WorkDatabase>(
        name = dbFile
    )
}
