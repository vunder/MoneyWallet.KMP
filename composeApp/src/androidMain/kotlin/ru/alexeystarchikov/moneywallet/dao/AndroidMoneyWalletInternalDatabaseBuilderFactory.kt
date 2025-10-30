package ru.alexeystarchikov.moneywallet.dao

import android.content.Context
import androidx.room.RoomDatabase

class AndroidMoneyWalletInternalDatabaseBuilderFactory(private val context: Context) :
    MoneyWalletInternalDatabaseBuilderFactory {
    override fun create(databaseName: String): RoomDatabase.Builder<MoneyWalletDatabaseInternal> =
        getMoneyWalletDatabaseInternalBuilder(context, databaseName)
}