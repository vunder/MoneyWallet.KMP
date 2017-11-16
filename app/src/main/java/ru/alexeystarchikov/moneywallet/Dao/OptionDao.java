package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Query;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Option;

/**
 * Created by alexe on 16.11.2017.
 */

@Dao
public interface OptionDao {

    @Query("SELECT * FROM Option")
    List<Option> getAll();

}
