package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Room
import androidx.room3.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.documentDirectory

@OptIn(ExperimentalForeignApi::class)
inline fun <reified T : RoomDatabase> getDatabaseBuilder(databaseName: String): RoomDatabase.Builder<T> {
    val documentDirectory = documentDirectory()
    val dbFile = Path(documentDirectory, databaseName).toString()
    return Room.databaseBuilder<T>(name = dbFile)
}
