package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.Ignore;
import android.arch.persistence.room.PrimaryKey;

@Entity(tableName = "BudgetReceiver")
public class BudgetReceiver {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "BudgetReceiverID")
    private int mId;
    @ColumnInfo(name = "ParentBudgetBudgetID")
    private int mBudgetId;
    @ColumnInfo(name = "ReceiverReceiverID")
    private int mReceiverId;

    public BudgetReceiver() {

    }

	@Ignore
    public BudgetReceiver(int receiverId, int budgetId) {
        mReceiverId = receiverId;
        mBudgetId = budgetId;
    }

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

    public int getBudgetId() {
        return mBudgetId;
    }

    public void setBudgetId(int budgetId) {
        mBudgetId = budgetId;
    }

    public int getReceiverId() {
        return mReceiverId;
    }

    public void setReceiverId(int receiverId) {
        mReceiverId = receiverId;
    }

}
