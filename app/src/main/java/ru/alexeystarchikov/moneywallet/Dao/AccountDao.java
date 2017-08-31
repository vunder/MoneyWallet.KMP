package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Insert;

import ru.alexeystarchikov.moneywallet.Models.Account;

/**
 * Created by alexe on 31.08.2017.
 */

@Dao
public interface AccountDao {

    @Insert
    void add(Account account);

}
