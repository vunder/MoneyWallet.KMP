package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Insert;
import android.arch.persistence.room.Query;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.VersionChange;

/**
 * Created by alexe on 31.08.2017.
 */

@Dao
public interface VersionChangeDao {

    @Query("SELECT * FROM VersionChange ORDER BY VersionMajor, VersionMinor, ChangeType")
    List<VersionChange> getAllChanges();
}
