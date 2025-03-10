package ru.alexeystarchikov.moneywallet.dao

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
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

    val serviceDao: ServiceDao
        get() = mDatabaseInternal.serviceDao

    fun recreate() {
        // TODO: fix database recreation
//        mDatabaseInternal =
//            MoneyWalletDatabaseInternal.createInstance(context, "moneywallet.sqlite")
    }

    suspend fun runInTransaction(body: suspend () -> Unit) =
        mDatabaseInternal.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                body()
            }
        }

    //Exposing Room methods
    fun close() {
        mDatabaseInternal.close()
    }

    suspend fun notifyTableChange(tableName: String) {
        mDatabaseInternal.invalidationTracker.refresh(tableName)
    }
}
