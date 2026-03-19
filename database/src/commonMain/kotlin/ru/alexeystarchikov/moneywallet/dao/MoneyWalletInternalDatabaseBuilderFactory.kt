package ru.alexeystarchikov.moneywallet.dao

import androidx.room.RoomDatabase

interface MoneyWalletInternalDatabaseBuilderFactory {
    fun create(databaseName: String): RoomDatabase.Builder<MoneyWalletDatabaseInternal>
}