package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import platform.Foundation.NSHomeDirectory

fun getWorkDatabaseBuilder(databaseName: String): RoomDatabase.Builder<WorkDatabase> {
    val dbFile = NSHomeDirectory() + "/" + databaseName
    return Room.databaseBuilder<WorkDatabase>(
        name = dbFile,
        factory = { WorkDatabase::class.instantiateImpl() }
    )
}