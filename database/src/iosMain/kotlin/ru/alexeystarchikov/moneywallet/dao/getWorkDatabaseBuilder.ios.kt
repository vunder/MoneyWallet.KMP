package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase
import ru.alexeystarchikov.moneywallet.documentDirectory

@OptIn(ExperimentalForeignApi::class)
fun getWorkDatabaseBuilder(databaseName: String): RoomDatabase.Builder<WorkDatabase> {
    val documentDirectory = documentDirectory()
    val dbFile = Path(documentDirectory, databaseName).toString()
    return Room.databaseBuilder<WorkDatabase>(
        name = dbFile
    )
}
