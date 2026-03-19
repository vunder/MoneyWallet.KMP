package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import ru.alexeystarchikov.moneywallet.application.IOSFileManager

fun getMoneyWalletDatabaseInternalBuilder(databaseName: String): RoomDatabase.Builder<MoneyWalletDatabaseInternal> {
    val dbFile = IOSFileManager().getDatabasePath(databaseName).toString()
    return Room.databaseBuilder<MoneyWalletDatabaseInternal>(
        name = dbFile
    )
}