package ru.alexeystarchikov.moneywallet.models;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "BudgetAccount",
        indices = {
                @Index(name = "BudgetAccountBudgetIndex", value = "ParentBudgetBudgetID"),
                @Index(name = "BudgetAccountAccountIndex", value = "AccountAccountID")
        }
)
public class BudgetAccount {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "BudgetAccountID")
    private int mId;
    @ColumnInfo(name = "ParentBudgetBudgetID")
    private int mBudgetId;
    @ColumnInfo(name = "AccountAccountID")
    private int mAccountId;

    public BudgetAccount() {

    }

    @Ignore
    public BudgetAccount(int accountId, int budgetId) {
        mAccountId = accountId;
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

    public int getAccountId() {
        return mAccountId;
    }

    public void setAccountId(int accountId) {
        mAccountId = accountId;
    }

}
