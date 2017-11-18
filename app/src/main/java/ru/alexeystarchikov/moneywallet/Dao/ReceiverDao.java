package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.lifecycle.LiveData;
import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Query;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Receiver;

/**
 * Created by alexe on 28.10.2017.
 */

@Dao
public interface ReceiverDao {

    @Query("SELECT * FROM Receiver WHERE ReceiverID=:id")
    Receiver get(int id);

    @Query("SELECT * FROM Receiver ORDER BY Name")
    List<Receiver> all();

    @Query("SELECT * FROM Receiver ORDER BY Name")
    LiveData<List<Receiver>> getAll();

    @Query("SELECT * FROM Receiver WHERE Name LIKE :query ORDER BY Name")
    LiveData<List<Receiver>> getAll(String query);

}
