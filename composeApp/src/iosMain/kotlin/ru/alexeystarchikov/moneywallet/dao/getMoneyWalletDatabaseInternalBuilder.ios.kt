package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.io.files.Path
import platform.Foundation.NSHomeDirectory
import ru.alexeystarchikov.moneywallet.preferences.database.application.FileManagerImpl

fun getMoneyWalletDatabaseInternalBuilder(databaseName: String): RoomDatabase.Builder<MoneyWalletDatabaseInternal> {
    val dbFile = FileManagerImpl().getDatabasePath(databaseName).toString()
    return Room.databaseBuilder<MoneyWalletDatabaseInternal>(
        name = dbFile
    )
}