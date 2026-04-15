package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import ru.alexeystarchikov.moneywallet.application.getBaseDir
import java.io.File

inline fun <reified T : RoomDatabase> getDatabaseBuilder(databaseName: String): RoomDatabase.Builder<T> {
    val databasesDir = File(getBaseDir().toString(), "databases")
    val dbFile = File(databasesDir, databaseName)
    return Room.databaseBuilder<T>(name = dbFile.absolutePath)
}
