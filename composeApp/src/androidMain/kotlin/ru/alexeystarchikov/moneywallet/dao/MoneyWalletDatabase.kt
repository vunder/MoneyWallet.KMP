package ru.alexeystarchikov.moneywallet.dao

import android.annotation.SuppressLint
import android.content.Context
import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.SupportSQLiteQuery
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.BudgetRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CategoryRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.ProjectRepository

class MoneyWalletDatabase(private var mDatabaseInternal: MoneyWalletDatabaseInternal) {
    val currencyRepo by lazy { CurrencyRepository(mDatabaseInternal.currencyDao) }

    val currencyDao: CurrencyDao
        get() = mDatabaseInternal.currencyDao

    val currencyRateDao: CurrencyRateDao
        get() = mDatabaseInternal.currencyRateDao

    val accountRepo by lazy { AccountRepository(mDatabaseInternal.accountDao) }

    val accountDao: AccountDao
        get() = mDatabaseInternal.accountDao

    val categoryRepo by lazy { CategoryRepository(mDatabaseInternal.categoryDao) }

    val categoryDao: CategoryDao
        get() = mDatabaseInternal.categoryDao

    val projectRepo by lazy { ProjectRepository(mDatabaseInternal.projectDao) }

    val projectDao: ProjectDao
        get() = mDatabaseInternal.projectDao

    val transactionDao: TransactionDao
        get() = mDatabaseInternal.transactionDao

    val tagDao: TagDao
        get() = mDatabaseInternal.tagDao

    val budgetRepo by lazy { BudgetRepository(mDatabaseInternal.budgetDao) }

    val budgetDao: BudgetDao
        get() = mDatabaseInternal.budgetDao

    val scheduledTransactionDao: ScheduledTransactionDao
        get() = mDatabaseInternal.scheduledTransactionDao

    val receiverDao: ReceiverDao
        get() = mDatabaseInternal.receiverDao

    val optionDao: OptionDao
        get() = mDatabaseInternal.optionDao

    val historyScheduledTransactionDao: HistoryScheduledTransactionDao
        get() = mDatabaseInternal.historyScheduledTransactionDao

    val idReferenceDao: IdReferenceDao
        get() = mDatabaseInternal.idReferenceDao

    fun recreate(context: Context) {
        mDatabaseInternal =
            MoneyWalletDatabaseInternal.createInstance(context, "moneywallet.sqlite")
    }

    fun runInTransaction(body: Runnable) = mDatabaseInternal.runInTransaction(body)

    //Exposing Room methods
    fun close() {
        mDatabaseInternal.close()
    }

    val openHelper: SupportSQLiteOpenHelper
        get() = mDatabaseInternal.openHelper

    fun query(query: String, args: Array<Any>?): Cursor {
        return mDatabaseInternal.query(query, args)
    }

    fun query(query: SupportSQLiteQuery?): Cursor {
        return mDatabaseInternal.query(query!!)
    }

    @SuppressLint("RestrictedApi")
    fun notifyTableChange(tableName: String) =
        mDatabaseInternal.invalidationTracker.notifyObserversByTableNames(tableName)

    companion object {
        @Synchronized
        fun createInstance(context: Context): MoneyWalletDatabase {
            return MoneyWalletDatabase(
                MoneyWalletDatabaseInternal.createInstance(
                    context,
                    "moneywallet.sqlite"
                )
            )
        }

        @Synchronized
        fun createInstance(context: Context, databaseName: String): MoneyWalletDatabase {
            return MoneyWalletDatabase(
                MoneyWalletDatabaseInternal.createInstance(
                    context,
                    databaseName
                )
            )
        }
    }
}
