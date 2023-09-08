package ru.alexeystarchikov.moneywallet.dagger.initializers

import android.content.Context
import androidx.startup.Initializer
import ru.alexeystarchikov.moneywallet.dagger.InitializerEntryPoint
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import javax.inject.Inject

class DatabaseInitializer : Initializer<MoneyWalletDatabase> {
    @Inject
    lateinit var database: MoneyWalletDatabase

    override fun create(context: Context): MoneyWalletDatabase {
        InitializerEntryPoint.resolve(context).inject(this)
        return database
    }

    override fun dependencies(): MutableList<Class<out Initializer<*>>> {
        return mutableListOf()
    }
}