package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.PrimaryKey;

/**
 * Created by alexe on 03.09.2017.
 */

@Entity(tableName = "BudgetAccount")
public class BudgetAccount {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "BudgetAccountID")
    private int mId;
    @ColumnInfo(name = "ParentBudgetBudgetID")
    private int mBudgetId;
    @ColumnInfo(name = "AccountAccountID")
    private int mAccountId;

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

    public int getAccountId() {
        return mAccountId;
    }

    public void setAccountId(int accountId) {
        mAccountId = accountId;
    }

}
