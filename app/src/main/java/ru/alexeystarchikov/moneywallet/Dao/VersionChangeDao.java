package ru.alexeystarchikov.moneywallet.Dao;

import androidx.room.Dao;
import androidx.room.Query;

import java.util.List;

import ru.alexeystarchikov.moneywallet.models.VersionChange;

/**
 * Created by alexe on 31.08.2017.
 */

@Dao
public interface VersionChangeDao {

    @Query("SELECT * FROM VersionChange ORDER BY VersionMajor, VersionMinor, ChangeType")
    List<VersionChange> getAll();
}
