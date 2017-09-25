package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.room.Database;
import android.arch.persistence.room.Room;
import android.arch.persistence.room.RoomDatabase;
import android.content.Context;

import ru.alexeystarchikov.moneywallet.Models.VersionChange;

/**
 * Created by alexe on 31.08.2017.
 */

@Database(entities = { VersionChange.class }, version = 1)
public abstract class ChangelogDatabase extends RoomDatabase {

    public abstract VersionChangeDao getChangelogDao();


    private static ChangelogDatabase mInstance;

    public static ChangelogDatabase getInstance(Context context) {
        if (mInstance == null) {
            mInstance = Room.databaseBuilder(context, ChangelogDatabase.class, "res/raw/whatsnew.sqlite")
                    .allowMainThreadQueries()
                    .build();
        }
        return mInstance;
    }

}
