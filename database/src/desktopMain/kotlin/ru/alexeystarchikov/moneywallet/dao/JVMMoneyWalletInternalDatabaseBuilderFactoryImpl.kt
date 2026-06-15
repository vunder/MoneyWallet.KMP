package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.RoomDatabase

class JVMMoneyWalletInternalDatabaseBuilderFactory : MoneyWalletInternalDatabaseBuilderFactory {
    override fun create(databaseName: String): RoomDatabase.Builder<MoneyWalletDatabaseInternal> =
        getDatabaseBuilder(databaseName)
}
