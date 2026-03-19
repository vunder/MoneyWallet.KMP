package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.io.files.Path
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
fun getMoneyWalletDatabaseInternalBuilder(databaseName: String): RoomDatabase.Builder<MoneyWalletDatabaseInternal> {
    val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    val dbFile = Path(documentDirectory?.path() ?: "", "databases", databaseName).toString()
    return Room.databaseBuilder<MoneyWalletDatabaseInternal>(
        name = dbFile
    )
}
