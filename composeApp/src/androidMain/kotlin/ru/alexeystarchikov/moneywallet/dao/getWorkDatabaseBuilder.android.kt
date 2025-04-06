package ru.alexeystarchikov.moneywallet.dao

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.WorkDatabase

fun getWorkDatabaseBuilder(
    context: Context,
    databaseName: String
): RoomDatabase.Builder<WorkDatabase> {
    val dbFile = context.getDatabasePath(databaseName)
    return Room.databaseBuilder<WorkDatabase>(
        context = context.applicationContext,
        name = dbFile.absolutePath
    )
}