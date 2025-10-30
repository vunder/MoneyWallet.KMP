package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import ru.alexeystarchikov.moneywallet.application.JVMFileManager
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import java.io.File

fun getWorkDatabaseBuilder(databaseName: String): RoomDatabase.Builder<WorkDatabase> {
    val dbFile = File(JVMFileManager().getDatabasePath(databaseName).toString())
    return Room.databaseBuilder<WorkDatabase>(
        name = dbFile.absolutePath
    )
}
