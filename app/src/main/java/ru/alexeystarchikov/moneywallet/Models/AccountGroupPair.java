package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.PrimaryKey;

/**
 * Created by alexe on 03.09.2017.
 */

@Entity(tableName = "AccountGroupPair")
public class AccountGroupPair {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "AccountGroupPairID")
    private int mId;
    @ColumnInfo(name = "ParentGroupAccountsGroupID")
    private int mAccountGroupId;
    @ColumnInfo(name = "AccountAccountID")
    private int mAccountId;

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

    public int getAccountGroupId() {
        return mAccountGroupId;
    }

    public void setAccountGroupId(int accountGroupId) {
        mAccountGroupId = accountGroupId;
    }

    public int getAccountId() {
        return mAccountId;
    }

    public void setAccountId(int accountId) {
        mAccountId = accountId;
    }
}
