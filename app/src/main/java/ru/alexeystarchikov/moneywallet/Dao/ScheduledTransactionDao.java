package ru.alexeystarchikov.moneywallet.Dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

import ru.alexeystarchikov.moneywallet.models.ScheduledSplit;
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction;

@Dao
public interface ScheduledTransactionDao {

    @Insert
    long add(ScheduledTransaction scheduledTransaction);

    @Insert
    long add(ScheduledSplit scheduledSplit);

    @Update
    void update(ScheduledTransaction scheduledTransaction);

    @Update
    void update(ScheduledSplit scheduledSplit);

    @Delete
    void remove(ScheduledTransaction scheduledTransaction);

    @Query("DELETE FROM ScheduledSplit WHERE ParentTransactionScheduleID=:scheduledTransactionId")
    void removeSplits(int scheduledTransactionId);

    @Delete
    void remove(ScheduledSplit scheduledSplit);

    @Query("DELETE FROM ScheduledSplit WHERE SplitID=:scheduledSplitId")
    void removeSplit(int scheduledSplitId);

    @Query("SELECT * FROM ScheduledTransaction")
    List<ScheduledTransaction> getAll();

    @Query("SELECT * FROM ScheduledTransaction WHERE Type<>0 ORDER BY NextPayDate")
    List<ScheduledTransaction> getSchedule();

    @Query("SELECT * FROM ScheduledTransaction WHERE Type<>0 AND date(NextPayDate)=date(:date) ORDER BY NextPayDate")
    List<ScheduledTransaction> getSchedule(String date);

    @Query("SELECT * FROM ScheduledTransaction WHERE Type<>0 ORDER BY NextPayDate")
    LiveData<List<ScheduledTransaction>> getLiveSchedule();

    @Query("SELECT * FROM ScheduledTransaction WHERE ScheduleID=:id LIMIT 1")
    ScheduledTransaction get(int id);

    @Query("SELECT * FROM ScheduledTransaction WHERE OtherTransactionScheduleID=:id LIMIT 1")
    ScheduledTransaction getOther(int id);

    @Query("SELECT count() > 0 FROM ScheduledSplit WHERE ParentTransactionScheduleID=:transactionId")
    boolean hasSplits(int transactionId);

    @Query("SELECT * FROM ScheduledSplit WHERE ParentTransactionScheduleID=:transactionId")
    List<ScheduledSplit> getSplits(int transactionId);

    @Query("SELECT * FROM ScheduledSplit WHERE SplitID=:splitId")
    ScheduledSplit getSplit(int splitId);

}
