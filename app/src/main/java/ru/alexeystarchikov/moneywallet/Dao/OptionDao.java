package ru.alexeystarchikov.moneywallet.Dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

import androidx.room.Update;
import ru.alexeystarchikov.moneywallet.Models.Option;

@Dao
public interface OptionDao {

    @Query("SELECT * FROM Option")
    List<Option> getAll();

    @Insert
    long add(Option option);

    @Update
    void update(Option option);

    @Delete
    void remove(Option option);

    @Query("SELECT * FROM Option WHERE Name=:name LIMIT 1")
    Option find(String name);

}
