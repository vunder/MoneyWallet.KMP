package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.ConstructedBy
import androidx.room3.DaoReturnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.paging.PagingSourceDaoReturnTypeConverter
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import ru.alexeystarchikov.moneywallet.dao.migrations.Fts
import ru.alexeystarchikov.moneywallet.dao.migrations.Indices
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration10
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration11
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration12
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration13
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration14
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration15
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration16
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration17
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration18
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration19
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration2
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration20
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration21
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration22
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration23
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration24
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration25
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration26
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration27
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration28
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration29
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration3
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration30
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration31
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration32
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration33
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration34
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration35
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration36
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration37
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration38
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration39
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration40
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration4
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration41
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration5
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration6
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration7
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration8
import ru.alexeystarchikov.moneywallet.dao.migrations.Migration9
import ru.alexeystarchikov.moneywallet.dao.migrations.Triggers
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetAccount
import ru.alexeystarchikov.moneywallet.models.BudgetCategory
import ru.alexeystarchikov.moneywallet.models.BudgetProject
import ru.alexeystarchikov.moneywallet.models.BudgetReceiver
import ru.alexeystarchikov.moneywallet.models.BudgetTag
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.models.HistoryBudget
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetAccount
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetCategory
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetProject
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetReceiver
import ru.alexeystarchikov.moneywallet.models.HistoryBudgetTag
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledSplit
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTag
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.IdReference
import ru.alexeystarchikov.moneywallet.models.Option
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.models.TagScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.TagTransaction
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionImage
import ru.alexeystarchikov.moneywallet.models.TransactionLocation
import ru.alexeystarchikov.moneywallet.models.Version

const val DB_VERSION = 41
val ALL_MIGRATIONS = arrayOf(
    Migration2.MIGRATION,
    Migration3.MIGRATION,
    Migration4.MIGRATION,
    Migration5.MIGRATION,
    Migration6.MIGRATION,
    Migration7.MIGRATION,
    Migration8.MIGRATION,
    Migration9.MIGRATION,
    Migration10.MIGRATION,
    Migration11.MIGRATION,
    Migration12.MIGRATION,
    Migration13.MIGRATION,
    Migration14.MIGRATION,
    Migration15.MIGRATION,
    Migration16.MIGRATION,
    Migration17.MIGRATION,
    Migration18.MIGRATION,
    Migration19.MIGRATION,
    Migration20.MIGRATION,
    Migration21.MIGRATION,
    Migration22.MIGRATION,
    Migration23.MIGRATION,
    Migration24.MIGRATION,
    Migration25.MIGRATION,
    Migration26.MIGRATION,
    Migration27.MIGRATION,
    Migration28.MIGRATION,
    Migration29.MIGRATION,
    Migration30.MIGRATION,
    Migration31.MIGRATION,
    Migration32.MIGRATION,
    Migration33.MIGRATION,
    Migration34.MIGRATION,
    Migration35.MIGRATION,
    Migration36.MIGRATION,
    Migration37.MIGRATION,
    Migration38.MIGRATION,
    Migration39.MIGRATION,
    Migration40.MIGRATION,
    Migration41.MIGRATION,
)

@Database(
    entities = [
        Account::class, AccountGroupPair::class, AccountsGroup::class, BudgetAccount::class,
        BudgetCategory::class, BudgetProject::class, BudgetReceiver::class, Budget::class,
        Category::class, Currency::class, CurrencyRate::class, HistoryScheduledSplit::class,
        HistoryScheduledTransaction::class, Option::class, Project::class, Receiver::class,
        ScheduledSplit::class, ScheduledTransaction::class, Split::class, Transaction::class,
        TransactionImage::class, TransactionLocation::class, Version::class, Tag::class,
        TagTransaction::class, BudgetTag::class, TagScheduledTransaction::class,
        HistoryScheduledTag::class, HistoryBudget::class, HistoryBudgetAccount::class,
        HistoryBudgetCategory::class, HistoryBudgetProject::class, HistoryBudgetReceiver::class,
        HistoryBudgetTag::class,
        IdReference::class
    ],
    version = DB_VERSION
)
@DaoReturnTypeConverters(PagingSourceDaoReturnTypeConverter::class)
@ConstructedBy(MoneyWalletInternalDatabaseConstructor::class)
abstract class MoneyWalletDatabaseInternal : RoomDatabase() {
    abstract val currencyDao: CurrencyDao
    abstract val currencyRateDao: CurrencyRateDao
    abstract val accountDao: AccountDao
    abstract val categoryDao: CategoryDao
    abstract val projectDao: ProjectDao
    abstract val transactionDao: TransactionDao
    abstract val tagDao: TagDao
    abstract val budgetDao: BudgetDao
    abstract val scheduledTransactionDao: ScheduledTransactionDao
    abstract val receiverDao: ReceiverDao
    abstract val optionDao: OptionDao
    abstract val historyScheduledTransactionDao: HistoryScheduledTransactionDao
    abstract val idReferenceDao: IdReferenceDao
    abstract val serviceDao: ServiceDao

    companion object {
        const val CHANNEL_ID = "database_errors_channel"

        fun createInstance(builder: Builder<MoneyWalletDatabaseInternal>): MoneyWalletDatabaseInternal =
            builder
                .addMigrations(*ALL_MIGRATIONS)
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .addCallback(object : Callback() {
                    override suspend fun onCreate(connection: SQLiteConnection) {
                        super.onCreate(connection)

                        val dbVersion =
                            connection.prepare("SELECT AndroidVersion FROM Version ORDER BY VersionID DESC LIMIT 1")
                                .use { cursor ->
                                    if (cursor.step())
                                        cursor.getInt(0)
                                    else
                                        0
                                }
                        if (dbVersion == 0 || dbVersion < ALL_MIGRATIONS.last().endVersion)
                            ALL_MIGRATIONS.last().doUpdateVersion(connection)
                        // Populate database
                        DatabasePopulator().populate(connection)
                        // Create and populate FTS5 virtual tables
                        Fts.initialize(connection)
                        // Creating triggers and indices
                        Triggers.createTriggers(connection)
                        Indices.createIndices(connection)
                    }
                })
                .build()
    }
}

@Suppress("NO_ACTUAL_FOR_EXPECT", "EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
expect object MoneyWalletInternalDatabaseConstructor :
    RoomDatabaseConstructor<MoneyWalletDatabaseInternal> {
    override fun initialize(): MoneyWalletDatabaseInternal
}
