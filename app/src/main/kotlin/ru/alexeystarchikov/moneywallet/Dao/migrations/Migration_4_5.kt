package ru.alexeystarchikov.moneywallet.Dao.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import java.util.*

object Migration_4_5 {
    @JvmStatic
    val MIGRATION: Migration = object : Migration(4, 5) {
        override fun migrate(database: SupportSQLiteDatabase) {
            addSyncIdColumn(database, "Account")
            addSyncIdColumn(database, "AccountGroupPair")
            addSyncIdColumn(database, "AccountsGroup")
            addSyncIdColumn(database, "Budget")
            addSyncIdColumn(database, "BudgetAccount")
            addSyncIdColumn(database, "BudgetCategory")
            addSyncIdColumn(database, "BudgetProject")
            addSyncIdColumn(database, "BudgetReceiver")
            addSyncIdColumn(database, "Category")
            addSyncIdColumn(database, "Currency")
            addSyncIdColumn(database, "CurrencyRate")
            addSyncIdColumn(database, "HistoryScheduledSplit")
            addSyncIdColumn(database, "HistoryScheduledTransaction")
            addSyncIdColumn(database, "Option")
            addSyncIdColumn(database, "Project")
            addSyncIdColumn(database, "Receiver")
            addSyncIdColumn(database, "ScheduledSplit")
            addSyncIdColumn(database, "ScheduledTransaction")
            addSyncIdColumn(database, "Split")
            addSyncIdColumn(database, "Tags")
            addSyncIdColumn(database, "TagTransaction")
            addSyncIdColumn(database, "Transaction")
            addSyncIdColumn(database, "TransactionImage")
            addSyncIdColumn(database, "TransactionLocation")

            var hasVersion: Boolean
            database.query("SELECT *FROM Version WHERE VersionMajor=2 AND VersionMinor=22").use { cursor ->
                hasVersion = cursor.moveToNext()
            }
            if (!hasVersion)
                database.execSQL("INSERT INTO Version (Date,VersionMajor,VersionMinor,AndroidVersion) VALUES('${DateTypeConverter.toString(Calendar.getInstance(Locale.getDefault()).time)}',2,22,5)")
        }

        private fun addSyncIdColumn(database: SupportSQLiteDatabase, tableName: String) {
            database.execSQL("ALTER TABLE `${tableName}` ADD COLUMN `SyncId` TEXT NOT NULL DEFAULT '00000000-0000-0000-0000-000000000000'")
            database.execSQL("UPDATE `${tableName}` SET SyncId=(select substr(u,1,8)||'-'||substr(u,9,4)||'-4'||substr(u,13,3)|| '-'||v||substr(u,17,3)||'-'||substr(u,21,12) from (select upper(hex(randomblob(16))) as u, substr('89ab',abs(random()) % 4 + 1, 1) as v, ROWID))")
        }
    }
}