package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import java.io.File

fun getMoneyWalletDatabaseInternalBuilder(databaseName: String) : RoomDatabase.Builder<MoneyWalletDatabaseInternal> {
    val dbFile = File(System.getProperty("java.io.tmpdir"), databaseName)
    return Room.databaseBuilder<MoneyWalletDatabaseInternal>(
        name = dbFile.absolutePath
    )
}
