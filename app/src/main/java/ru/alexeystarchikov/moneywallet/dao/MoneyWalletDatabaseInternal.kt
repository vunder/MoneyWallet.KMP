package ru.alexeystarchikov.moneywallet.dao

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.alexeystarchikov.moneywallet.MainActivity
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.migrations.*
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.models.*
import ru.alexeystarchikov.moneywallet.models.Currency
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.random.Random

const val DB_VERSION = 19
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
    Migration19.MIGRATION
)

@Database(
    entities = [
        Account::class, AccountGroupPair::class, AccountsGroup::class, BudgetAccount::class,
        BudgetCategory::class, BudgetProject::class, BudgetReceiver::class, Budget::class,
        Category::class, Currency::class, CurrencyRate::class, HistoryScheduledSplit::class,
        HistoryScheduledTransaction::class, Option::class, Project::class, Receiver::class,
        ScheduledSplit::class, ScheduledTransaction::class, Split::class, Transaction::class,
        TransactionImage::class, TransactionLocation::class, Version::class, Tag::class,
        TagTransaction::class,
        IdReference::class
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
    abstract val idReferenceDao: IdReferenceDao

//    private class PopulateDbTask internal constructor(private val context: Context, private val supportSQLiteDatabase: SupportSQLiteDatabase) : AsyncTask<Void?, Void?, Void?>() {
//        override fun doInBackground(vararg params: Void?): Void? {
//            DatabasePopulator().populate(context, supportSQLiteDatabase)
//            return null
//        }
//    }

    companion object {
        const val CHANNEL_ID = "database_errors_channel"

        @Synchronized
        fun createInstance(context: Context, databaseName: String): MoneyWalletDatabaseInternal {
            try {
                return Room.databaseBuilder(
                    context,
                    MoneyWalletDatabaseInternal::class.java,
                    databaseName
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    //                .fallbackToDestructiveMigrationOnDowngrade()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)

                            val dbVersion =
                                db.query("SELECT AndroidVersion FROM Version ORDER BY VersionID DESC LIMIT 1")
                                    .use { cursor ->
                                        if (cursor.moveToNext())
                                            cursor.getInt(0)
                                        else
                                            0
                                    }
                            if (dbVersion == 0 || dbVersion < ALL_MIGRATIONS.last().endVersion)
                                ALL_MIGRATIONS.last().doUpdateVersion(db)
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

//                            var checkResult = db.query("PRAGMA integrity_check;").use { cursor ->
//                                cursor.moveToNext()
//                                cursor.getString(0)
//                            }
//                            if (checkResult.lowercase().contains("wrong # of entries in index")) {
//                                db.execSQL("REINDEX")
//                                checkResult = db.query("PRAGMA integrity_check;").use { cursor ->
//                                    cursor.moveToNext()
//                                    cursor.getString(0)
//                                }
//                            }
//                            if (checkResult.lowercase() == "ok")
//                                return
//
//                            if (checkResult.isBlank()) {
//                                checkResult = db.query("PRAGMA quick_check;").use { cursor ->
//                                    cursor.moveToNext()
//                                    cursor.getString(0)
//                                }
//                                if (checkResult.isBlank() || checkResult.lowercase() == "ok")
//                                    return
//                            }
//                            throw Exception("Integrity check: $checkResult")
                        }
                    })
                    .allowMainThreadQueries()
                    .build()
            } catch (error: Exception) {
                CrashesHelper.logError(error, "MoneyWalletDatabaseInternal.createInstance")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val name = context.getString(R.string.notifications_db_error_channel_name)
                    val descriptionText =
                        context.getString(R.string.notifications_db_error_channel_description)
                    val importance = NotificationManager.IMPORTANCE_DEFAULT
                    val channel = NotificationChannel(CHANNEL_ID, name, importance)
                    channel.setShowBadge(false)
                    channel.description = descriptionText
                    // Register the channel with the system
                    val notificationManager =
                        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    notificationManager.createNotificationChannel(channel)
                }
                val notificationBuilder = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    Notification.Builder(context, CHANNEL_ID)
                else Notification.Builder(context))
                    .setSmallIcon(R.drawable.ic_stat_tile)
                notificationBuilder
                    .setSmallIcon(R.drawable.ic_stat_tile)
                    .setContentTitle(context.getString(R.string.notifications_db_error_load_title))

                val stackTrace = Thread.currentThread().stackTrace
                val callsCount =
                    stackTrace.count { it.className == MoneyWalletDatabaseInternal::javaClass.name && it.methodName == "createInstance" }
                if (callsCount > 1) {
                    // Called createInstance from catch block
                    notificationBuilder
                        .setContentText(context.getString(R.string.notifications_db_error_load_again_message))
                    if (ActivityCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                    )
                        NotificationManagerCompat.from(context)
                            .notify(Random.nextInt(), notificationBuilder.build())

                    throw StackOverflowError("Cannot create database instance")
                } else {
                    val savedFilesDir = File(context.filesDir.path + "/Copies")
                    if (!savedFilesDir.exists())
                        savedFilesDir.mkdir()

                    // Removing file
                    val dbFile = context.getDatabasePath(databaseName)
                    if (dbFile.exists()) {
                        val date =
                            SimpleDateFormat(
                                "yyyy-MM-dd-HH-mm-ss",
                                Locale.getDefault()
                            ).format(Date())
                        dbFile.copyTo(File("${savedFilesDir.path}/$date.sqlite"))
                        dbFile.delete()
                    }

                    val intent = Intent(context, MainActivity::class.java).apply {
                        putExtra("navigateTo", "database_preferences")
                        putExtra("scrollTo", "saved_backups")
                    }
                    val contentIntent = PendingIntent.getActivity(
                        context,
                        Random.nextInt(),
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    notificationBuilder
                        .setContentText(context.getString(R.string.notifications_db_error_load_message))
                        .setContentIntent(contentIntent)
                    if (ActivityCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                    )
                        NotificationManagerCompat.from(context)
                            .notify(Random.nextInt(), notificationBuilder.build())

                    return createInstance(context, databaseName)
                }
            }
        }
    }
}
