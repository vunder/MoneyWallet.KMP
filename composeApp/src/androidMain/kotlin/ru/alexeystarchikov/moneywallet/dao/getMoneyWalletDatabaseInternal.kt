package ru.alexeystarchikov.moneywallet.dao

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase

fun getMoneyWalletDatabaseInternalBuilder(context: Context, databaseName: String): RoomDatabase.Builder<MoneyWalletDatabaseInternal> {
    val dbFile = context.getDatabasePath(databaseName)
    return Room.databaseBuilder<MoneyWalletDatabaseInternal>(
        context = context.applicationContext,
        name = dbFile.absolutePath
    )
}