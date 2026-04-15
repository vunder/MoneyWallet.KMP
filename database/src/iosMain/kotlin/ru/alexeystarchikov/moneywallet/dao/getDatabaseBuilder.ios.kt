package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.documentDirectory

@OptIn(ExperimentalForeignApi::class)
inline fun <reified T : RoomDatabase> getDatabaseBuilder(databaseName: String): RoomDatabase.Builder<T> {
    val documentDirectory = documentDirectory()
    val dbFile = Path(documentDirectory, databaseName).toString()
    return Room.databaseBuilder<T>(name = dbFile)
}
