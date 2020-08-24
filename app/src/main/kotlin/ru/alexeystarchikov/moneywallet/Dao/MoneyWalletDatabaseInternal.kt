package ru.alexeystarchikov.moneywallet.Dao

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.alexeystarchikov.moneywallet.Dao.migrations.Indices.createIndices
import ru.alexeystarchikov.moneywallet.Dao.migrations.Migration_1_2
import ru.alexeystarchikov.moneywallet.Dao.migrations.Migration_2_3
import ru.alexeystarchikov.moneywallet.Dao.migrations.Migration_3_4
import ru.alexeystarchikov.moneywallet.Dao.migrations.Triggers.createTriggers
import ru.alexeystarchikov.moneywallet.Dao.migrations.Migration_4_5
import ru.alexeystarchikov.moneywallet.models.*

@Database(
        entities = [
            Account::class, AccountGroupPair::class, AccountsGroup::class, BudgetAccount::class,
            BudgetCategory::class, BudgetProject::class, BudgetReceiver::class, Budget::class,
            Category::class, Currency::class, CurrencyRate::class, HistoryScheduledSplit::class,
            HistoryScheduledTransaction::class, Option::class, Project::class, Receiver::class,
            ScheduledSplit::class, ScheduledTransaction::class, Split::class, Transaction::class,
            TransactionImage::class, TransactionLocation::class, Version::class, Tag::class,
            TagTransaction::class
        ],
        version = 5)
@TypeConverters(UUIDTypeConverter::class)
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

//    private class PopulateDbTask internal constructor(private val context: Context, private val supportSQLiteDatabase: SupportSQLiteDatabase) : AsyncTask<Void?, Void?, Void?>() {
//        override fun doInBackground(vararg params: Void?): Void? {
//            DatabasePopulator().populate(context, supportSQLiteDatabase)
//            return null
//        }
//    }

    companion object {
        @Synchronized
        fun createInstance(context: Context?, databaseName: String?): MoneyWalletDatabaseInternal {
            return Room.databaseBuilder(context!!, MoneyWalletDatabaseInternal::class.java, databaseName!!)
                    .addMigrations(
                            Migration_1_2.MIGRATION,
                            Migration_2_3.MIGRATION,
                            Migration_3_4.MIGRATION,
                            Migration_4_5.MIGRATION
                    ) //                .fallbackToDestructiveMigrationOnDowngrade()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            DatabasePopulator().populate(context, db)
                            //                        try {
//                            new PopulateDbTask(context, db).execute().get();
//                        } catch (ExecutionException | InterruptedException ignored) {
//                        }
                            createTriggers(db)
                            createIndices(db)
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                        }
                    })
                    .allowMainThreadQueries()
                    .build()
        }
    }
}