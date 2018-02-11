package ru.alexeystarchikov.moneywallet.Dao;

import android.arch.persistence.room.Dao;
import android.arch.persistence.room.Insert;
import android.arch.persistence.room.Query;
import android.arch.persistence.room.Update;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.HistoryScheduledSplit;
import ru.alexeystarchikov.moneywallet.Models.HistoryScheduledTransaction;

@Dao
public interface HistoryScheduledTransactionDao {

    @Insert
    long add(HistoryScheduledTransaction transaction);

    @Insert
    long add(HistoryScheduledSplit split);

    @Update
    void update(HistoryScheduledTransaction transaction);

    @Query("SELECT count() > 0 FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=:scheduledTransactionId")
    boolean hasHistory(int scheduledTransactionId);

    @Query("SELECT * FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=:scheduledTransactionId")
    List<HistoryScheduledTransaction> getHistory(int scheduledTransactionId);

    @Query("SELECT * FROM HistoryScheduledSplit WHERE ParentTransactionHistoryScheduleID=:historyScheduledTransactionId")
    List<HistoryScheduledSplit> getHistorySplits(int historyScheduledTransactionId);

    //4 - ScheduleEditHistory.Postpone
    @Query("SELECT * FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=:scheduledTransactionId AND EditMode<>4 ORDER BY HistoryScheduleID DESC LIMIT 1")
    HistoryScheduledTransaction getLastHistory(int scheduledTransactionId);

}
