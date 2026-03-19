package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.documentDirectory

@OptIn(ExperimentalForeignApi::class)
fun getMoneyWalletDatabaseInternalBuilder(databaseName: String): RoomDatabase.Builder<MoneyWalletDatabaseInternal> {
    val documentDirectory = documentDirectory()
    val dbFile = Path(documentDirectory, databaseName).toString()
    return Room.databaseBuilder<MoneyWalletDatabaseInternal>(
        name = dbFile
    )
}
