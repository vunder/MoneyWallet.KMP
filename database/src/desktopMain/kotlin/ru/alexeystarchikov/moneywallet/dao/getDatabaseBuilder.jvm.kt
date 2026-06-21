package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Room
import androidx.room3.RoomDatabase
import ru.alexeystarchikov.moneywallet.application.getBaseDir
import java.io.File

inline fun <reified T : RoomDatabase> getDatabaseBuilder(databaseName: String): RoomDatabase.Builder<T> {
    val databasesDir = File(getBaseDir().toString(), "databases")
    val dbFile = File(databasesDir, databaseName)
    return Room.databaseBuilder<T>(name = dbFile.absolutePath)
}
