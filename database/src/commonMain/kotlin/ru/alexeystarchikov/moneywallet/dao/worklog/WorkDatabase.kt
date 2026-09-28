package ru.alexeystarchikov.moneywallet.dao.worklog

import androidx.room3.ColumnTypeConverters
import androidx.room3.ConstructedBy
import androidx.room3.DaoReturnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.paging.PagingSourceDaoReturnTypeConverter
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import ru.alexeystarchikov.moneywallet.dao.worklog.migrations.Migration2
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import ru.alexeystarchikov.moneywallet.models.worklog.LaunchTypeTypeConverter
import ru.alexeystarchikov.moneywallet.models.worklog.StatusTypeConverter
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.models.worklog.Worklog

const val DB_VERSION = 2
val ALL_MIGRATIONS = arrayOf(
    Migration2.MIGRATION
)
@Database(
    entities = [Work::class, Worklog::class],
    version = DB_VERSION
)
@ColumnTypeConverters(
    DateTypeConverter::class,
    LaunchTypeTypeConverter::class,
    StatusTypeConverter::class
)
@DaoReturnTypeConverters(PagingSourceDaoReturnTypeConverter::class)
@ConstructedBy(WorkDatabaseConstructor::class)
abstract class WorkDatabase : IWorkDatabase, RoomDatabase() {
    abstract val work: WorkDao
    abstract val worklog: WorklogDao

    override val workDao: WorkDao
        get() = work
    override val worklogDao: WorklogDao
        get() = worklog

    companion object {
        fun createInstance(builder: Builder<WorkDatabase>) =
            builder
                .addMigrations(*ALL_MIGRATIONS)
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .build()
    }
}

@Suppress("NO_ACTUAL_FOR_EXPECT", "EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
expect object WorkDatabaseConstructor :
    RoomDatabaseConstructor<WorkDatabase> {
    override fun initialize(): WorkDatabase
}
