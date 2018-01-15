package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Query;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;

/**
 * Created by alexe on 25.10.2017.
 */

@Dao
public interface ScheduledTransactionDao {

    @Query("SELECT * FROM ScheduledTransaction")
    List<ScheduledTransaction> getAll();

    @Query("SELECT * FROM ScheduledTransaction WHERE Type<>0 ORDER BY NextPayDate")
    List<ScheduledTransaction> getSchedule();

    @Query("SELECT * FROM ScheduledTransaction WHERE ScheduleID=:id LIMIT 1")
    ScheduledTransaction get(int id);

    @Query("SELECT count() > 0 FROM ScheduledSplit WHERE ParentTransactionScheduleID=:transactionId")
    boolean hasSplits(int transactionId);

}
