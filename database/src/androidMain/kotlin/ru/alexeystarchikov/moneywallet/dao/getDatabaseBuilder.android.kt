package ru.alexeystarchikov.moneywallet.dao

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase

inline fun <reified T : RoomDatabase> getDatabaseBuilder(
    context: Context,
    databaseName: String
): RoomDatabase.Builder<T> {
    val dbFile = context.getDatabasePath(databaseName)
    return Room.databaseBuilder<T>(
        context = context.applicationContext,
        name = dbFile.absolutePath
    )
}
