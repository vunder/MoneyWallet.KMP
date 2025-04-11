package ru.alexeystarchikov.moneywallet.dao

import androidx.room.RoomDatabase

class IOSMoneyWalletInternalDatabaseBuilderFactory : MoneyWalletInternalDatabaseBuilderFactory {
    override fun create(databaseName: String): RoomDatabase.Builder<MoneyWalletDatabaseInternal> =
        getMoneyWalletDatabaseInternalBuilder(databaseName)
}