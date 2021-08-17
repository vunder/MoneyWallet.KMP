package ru.alexeystarchikov.moneywallet.dao

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.alexeystarchikov.moneywallet.dao.migrations.*
import ru.alexeystarchikov.moneywallet.dao.migrations.Indices
import ru.alexeystarchikov.moneywallet.dao.migrations.Triggers
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.models.*
import ru.alexeystarchikov.moneywallet.models.Currency
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.Exception

const val DB_VERSION = 11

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
    version = DB_VERSION
)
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
        fun createInstance(context: Context, databaseName: String): MoneyWalletDatabaseInternal {
            try {
                return Room.databaseBuilder(
                    context,
                    MoneyWalletDatabaseInternal::class.java,
                    databaseName
                )
                    .addMigrations(
                        Migration2.MIGRATION,
                        Migration3.MIGRATION,
                        Migration4.MIGRATION,
                        Migration5.MIGRATION,
                        Migration6.MIGRATION,
                        Migration7.MIGRATION,
                        Migration8.MIGRATION,
                        Migration9.MIGRATION,
                        Migration10.MIGRATION,
                        Migration11.MIGRATION
                    ) //                .fallbackToDestructiveMigrationOnDowngrade()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            DatabasePopulator().populate(context, db)
                            //                        try {
//                            new PopulateDbTask(context, db).execute().get();
//                        } catch (ExecutionException | InterruptedException ignored) {
//                        }
                            Triggers.createTriggers(db)
                            Indices.createIndices(db)
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)

                            var checkResult = db.query("PRAGMA integrity_check;").use { cursor ->
                                cursor.moveToNext()
                                cursor.getString(0)
                            }
                            if (checkResult.lowercase() == "ok")
                                return

                            if (checkResult.isBlank()) {
                                checkResult = db.query("PRAGMA quick_check;").use { cursor ->
                                    cursor.moveToNext()
                                    cursor.getString(0)
                                }
                                if (checkResult.isBlank() || checkResult.lowercase() == "ok")
                                    return
                            }
                            throw Exception("Integrity check: $checkResult")
                        }
                    })
                    .allowMainThreadQueries()
                    .build()
            } catch (error: Exception) {
                CrashesHelper.logError(error, "MoneyWalletDatabaseInternal.createInstance")
                val savedFilesDir = File(context.filesDir.path + "/Copies")
                if (!savedFilesDir.exists())
                    savedFilesDir.mkdir()

                // Removing file
                val dbFile = context.getDatabasePath(databaseName)
                if (dbFile.exists()) {
                    val date = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.getDefault()).format(Date())
                    dbFile.copyTo(File("${savedFilesDir.path}/$date.sqlite"))
                    dbFile.delete()
                }

                return createInstance(context, databaseName)
            }
        }
    }
}
