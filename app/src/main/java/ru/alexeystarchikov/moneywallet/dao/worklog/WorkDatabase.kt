package ru.alexeystarchikov.moneywallet.dao.worklog

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.models.worklog.Worklog

@Database(
    entities = [Work::class, Worklog::class],
    version = 1
)
abstract class WorkDatabase : RoomDatabase() {
    abstract val workDao: WorkDao
    abstract val worklogDao: WorklogDao

    companion object {
        @Synchronized
        fun createInstance(context: Context) =
            Room.databaseBuilder(context, WorkDatabase::class.java, "work.sqlite")
                .build()
    }
}
