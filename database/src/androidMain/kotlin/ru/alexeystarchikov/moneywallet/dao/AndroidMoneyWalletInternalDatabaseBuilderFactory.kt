package ru.alexeystarchikov.moneywallet.dao

import android.content.Context
import androidx.room3.RoomDatabase

class AndroidMoneyWalletInternalDatabaseBuilderFactory(private val context: Context) :
    MoneyWalletInternalDatabaseBuilderFactory {
    override fun create(databaseName: String): RoomDatabase.Builder<MoneyWalletDatabaseInternal> =
        getDatabaseBuilder(context, databaseName)
}
