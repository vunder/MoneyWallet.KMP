package ru.alexeystarchikov.moneywallet.Dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

import androidx.room.Update;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Models.Receiver;

@Dao
public interface ReceiverDao {

    @Insert
    long add(Receiver receiver);

    @Update
    void update(Receiver receiver);

    @Delete
    void delete(Receiver receiver);

    @Query("SELECT * FROM Receiver WHERE ReceiverID=:id")
    Receiver get(Integer id);

    @Query("SELECT * FROM Receiver ORDER BY Name")
    List<Receiver> all();

    @Query("SELECT count(*) > 0 FROM Receiver")
    LiveData<Boolean> hasItems();

    @Query("SELECT * FROM Receiver ORDER BY Name")
    LiveData<List<Receiver>> getAll();

    @Query("SELECT * FROM Receiver WHERE Name LIKE '%' || :query || '%' ORDER BY Name")
    LiveData<List<Receiver>> getAll(String query);

    @Query("SELECT * FROM Receiver WHERE Name=:name LIMIT 1")
    Receiver find(String name);

}
