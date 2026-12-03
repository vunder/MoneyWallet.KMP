package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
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
//        mDatabaseInternal.useWriterConnection { x ->
//            x.usePrepared("", { it.step() })
//        }
        mDatabaseInternal.invalidationTracker.refresh(tableName)
    }

    override suspend fun clearAllExceptCurrencies() {
        statement("PRAGMA defer_foreign_keys = ON") { step() }
        CLEARED_TABLES.forEach { statement("DELETE FROM `$it`") { step() } }
        DatabasePopulator().populateCategories { sql, bind -> statement(sql, bind) }
    }

    override suspend fun statement(sql: String, block: SQLiteStatement.() -> Unit) =
        mDatabaseInternal.useWriterConnection { transactor ->
            transactor.usePrepared(sql, block)
        }
}

// Everything except Currency, CurrencyRate and app metadata (Version, Option, IdReference)
private val CLEARED_TABLES = listOf(
    "HistoryBudgetAccount", "HistoryBudgetCategory", "HistoryBudgetProject", "HistoryBudgetReceiver",
    "HistoryBudgetTag", "HistoryBudget", "BudgetAccount", "BudgetCategory", "BudgetProject",
    "BudgetReceiver", "BudgetTag", "Budget", "HistoryScheduledTag", "HistoryScheduledSplit",
    "HistoryScheduledTransaction", "TagScheduledTransaction", "ScheduledSplit", "ScheduledTransaction",
    "TagTransaction", "TransactionImage", "TransactionLocation", "Split", "Transaction", "Tags",
    "AccountGroupPair", "AccountsGroup", "Account", "Receiver", "Category", "Project",
)
