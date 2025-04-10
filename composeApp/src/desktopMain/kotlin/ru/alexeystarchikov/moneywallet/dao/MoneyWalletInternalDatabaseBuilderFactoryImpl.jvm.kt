package ru.alexeystarchikov.moneywallet.dao

import androidx.room.RoomDatabase

class MoneyWalletInternalDatabaseBuilderFactoryImpl : MoneyWalletInternalDatabaseBuilderFactory {
    override fun create(databaseName: String): RoomDatabase.Builder<MoneyWalletDatabaseInternal> =
        getMoneyWalletDatabaseInternalBuilder(databaseName)
}