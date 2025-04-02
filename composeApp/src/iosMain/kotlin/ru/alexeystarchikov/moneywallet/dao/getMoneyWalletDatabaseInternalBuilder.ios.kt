package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import platform.Foundation.NSHomeDirectory

fun getMoneyWalletDatabaseInternalBuilder(databaseName: String): RoomDatabase.Builder<MoneyWalletDatabaseInternal> {
    val dbFile = NSHomeDirectory() + "/" + databaseName
    return Room.databaseBuilder<MoneyWalletDatabaseInternal>(
        name = dbFile,
        factory = { MoneyWalletDatabaseInternal::class.instantiateImpl() }
    )
}