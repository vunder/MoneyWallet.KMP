package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import ru.alexeystarchikov.moneywallet.application.getBaseDir
import java.io.File

fun getMoneyWalletDatabaseInternalBuilder(databaseName: String) : RoomDatabase.Builder<MoneyWalletDatabaseInternal> {
    val databasesDir = File(getBaseDir().toString(), "databases")
    val dbFile = File(databasesDir, databaseName)
    return Room.databaseBuilder<MoneyWalletDatabaseInternal>(
        name = dbFile.absolutePath
    )
}
