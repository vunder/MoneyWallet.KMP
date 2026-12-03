package ru.alexeystarchikov.moneywallet.dao

import androidx.sqlite.SQLiteStatement
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.BudgetRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CategoryRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.ProjectRepository

interface IMoneyWalletDatabase {
    val currencyRepo: CurrencyRepository
    val currencyDao: CurrencyDao
    val currencyRateDao: CurrencyRateDao
    val accountRepo: AccountRepository
    val accountDao: AccountDao
    val categoryRepo: CategoryRepository
    val categoryDao: CategoryDao
    val projectRepo: ProjectRepository
    val projectDao: ProjectDao
    val transactionDao: TransactionDao
    val tagDao: TagDao
    val budgetRepo: BudgetRepository
    val budgetDao: BudgetDao
    val scheduledTransactionDao: ScheduledTransactionDao
    val receiverDao: ReceiverDao
    val optionDao: OptionDao
    val historyScheduledTransactionDao: HistoryScheduledTransactionDao
    val idReferenceDao: IdReferenceDao
    val serviceDao: ServiceDao

    suspend fun runInTransaction(body: suspend () -> Unit)
    /** Deletes all data except currencies and re-adds default categories. Call inside [runInTransaction]. */
    suspend fun clearAllExceptCurrencies()
    suspend fun notifyTableChange(tableName: String)
    fun close()
    suspend fun statement(sql: String, block: SQLiteStatement.() -> Unit)
}