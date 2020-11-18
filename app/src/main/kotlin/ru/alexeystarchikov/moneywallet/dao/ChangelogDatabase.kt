package ru.alexeystarchikov.moneywallet.dao

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import ru.alexeystarchikov.moneywallet.models.VersionChange

@Database(entities = [VersionChange::class], version = 1)
abstract class ChangelogDatabase : RoomDatabase() {
    abstract val changelogDao: VersionChangeDao?

    companion object {
        private var mInstance: ChangelogDatabase? = null
        fun getInstance(context: Context?): ChangelogDatabase? {
            if (mInstance == null) {
                mInstance = Room.databaseBuilder(context!!, ChangelogDatabase::class.java, "res/raw/whatsnew.sqlite")
                        .allowMainThreadQueries()
                        .build()
            }
            return mInstance
        }
    }
}
