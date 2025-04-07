package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import java.io.File

fun getMoneyWalletDatabaseInternalBuilder(databaseName: String) : RoomDatabase.Builder<MoneyWalletDatabaseInternal> {
    val databasesDir = File(System.getProperty("user.dir"), "databases")
    val dbFile = File(databasesDir, databaseName)
    return Room.databaseBuilder<MoneyWalletDatabaseInternal>(
        name = dbFile.absolutePath
    )
}
