package ru.alexeystarchikov.moneywallet.dao.worklog

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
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
abstract class WorkDatabase : IWorkDatabase, RoomDatabase() {
    abstract override val workDao: WorkDao
    abstract override val worklogDao: WorklogDao

    companion object {
        @Synchronized
        fun createInstance(context: Context) =
            Room.databaseBuilder(context, WorkDatabase::class.java, "work.sqlite")
                .build()
    }
}
