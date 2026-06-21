package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.RoomDatabase

interface MoneyWalletInternalDatabaseBuilderFactory {
    fun create(databaseName: String): RoomDatabase.Builder<MoneyWalletDatabaseInternal>
}