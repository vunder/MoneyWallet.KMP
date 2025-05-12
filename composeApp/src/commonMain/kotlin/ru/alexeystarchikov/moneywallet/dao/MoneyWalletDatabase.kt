package ru.alexeystarchikov.moneywallet.dao

import androidx.room.immediateTransaction
import androidx.room.useReaderConnection
import androidx.room.useWriterConnection
import androidx.sqlite.SQLiteStatement
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.BudgetRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CategoryRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.dao.repositories.ProjectRepository

class MoneyWalletDatabase(
    private var mDatabaseInternal: MoneyWalletDatabaseInternal
) : IMoneyWalletDatabase {
    override val currencyRepo: CurrencyRepository by lazy { CurrencyRepositoryImpl(mDatabaseInternal.currencyDao) }

    override val currencyDao: CurrencyDao
        get() = mDatabaseInternal.currencyDao

    override val currencyRateDao: CurrencyRateDao
        get() = mDatabaseInternal.currencyRateDao

    override val accountRepo by lazy { AccountRepository(mDatabaseInternal.accountDao) }

    override val accountDao: AccountDao
        get() = mDatabaseInternal.accountDao

    override val categoryRepo by lazy { CategoryRepository(mDatabaseInternal.categoryDao) }

    override val categoryDao: CategoryDao
        get() = mDatabaseInternal.categoryDao

    override val projectRepo by lazy { ProjectRepository(mDatabaseInternal.projectDao) }

    override val projectDao: ProjectDao
        get() = mDatabaseInternal.projectDao

    override val transactionDao: TransactionDao
        get() = mDatabaseInternal.transactionDao

    override val tagDao: TagDao
        get() = mDatabaseInternal.tagDao

    override val budgetRepo by lazy { BudgetRepository(mDatabaseInternal.budgetDao) }

    override val budgetDao: BudgetDao
        get() = mDatabaseInternal.budgetDao

    override val scheduledTransactionDao: ScheduledTransactionDao
        get() = mDatabaseInternal.scheduledTransactionDao

    override val receiverDao: ReceiverDao
        get() = mDatabaseInternal.receiverDao

    override val optionDao: OptionDao
        get() = mDatabaseInternal.optionDao

    override val historyScheduledTransactionDao: HistoryScheduledTransactionDao
        get() = mDatabaseInternal.historyScheduledTransactionDao

    override val idReferenceDao: IdReferenceDao
        get() = mDatabaseInternal.idReferenceDao

    override val serviceDao: ServiceDao
        get() = mDatabaseInternal.serviceDao

    fun recreate() {
        // TODO: fix database recreation
//        mDatabaseInternal =
//            MoneyWalletDatabaseInternal.createInstance(context, "moneywallet.sqlite")
    }

    override suspend fun runInTransaction(body: suspend () -> Unit) =
        mDatabaseInternal.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                body()
            }
        }

    //Exposing Room methods
    override fun close() {
        mDatabaseInternal.close()
    }

    override suspend fun notifyTableChange(tableName: String) {
        mDatabaseInternal.useReaderConnection { x ->
            x.immediateTransaction {
                usePrepared("", { it.step() })
            }
        }
        mDatabaseInternal.invalidationTracker.refresh(tableName)
    }

    override suspend fun statement(sql: String, block: SQLiteStatement.() -> Unit) =
        mDatabaseInternal.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                usePrepared(sql, block)
            }
        }

}
