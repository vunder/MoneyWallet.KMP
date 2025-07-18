package ru.alexeystarchikov.moneywallet.dao.worklog

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import ru.alexeystarchikov.moneywallet.models.worklog.LaunchTypeTypeConverter
import ru.alexeystarchikov.moneywallet.models.worklog.StatusTypeConverter
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.models.worklog.Worklog

@Database(
    entities = [Work::class, Worklog::class],
    version = 1
)
@TypeConverters(
    UUIDTypeConverter::class,
    DateTypeConverter::class,
    LaunchTypeTypeConverter::class,
    StatusTypeConverter::class
)
@ConstructedBy(WorkDatabaseConstructor::class)
abstract class WorkDatabase : IWorkDatabase, RoomDatabase() {
    abstract val work: WorkDao
    abstract val worklog: WorklogDao

    override val workDao: WorkDao
        get() = work
    override val worklogDao: WorklogDao
        get() = worklogDao

    companion object {
        fun createInstance(builder: Builder<WorkDatabase>) =
            builder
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
