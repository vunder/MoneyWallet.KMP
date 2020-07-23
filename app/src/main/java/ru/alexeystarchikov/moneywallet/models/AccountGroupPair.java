package ru.alexeystarchikov.moneywallet.models;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "AccountGroupPair",
        indices = {
                @Index(name = "AccountGroupPairGroupIndex", value = "ParentGroupAccountsGroupID"),
                @Index(name = "AccountGroupPairAccountIndex", value = "AccountAccountID")
        }
)
public class AccountGroupPair {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "AccountGroupPairID")
    private int mId;
    @ColumnInfo(name = "ParentGroupAccountsGroupID")
    private int mAccountGroupId;
    @ColumnInfo(name = "AccountAccountID")
    private int mAccountId;

    public AccountGroupPair() {
    }

    public AccountGroupPair(int groupId, int accountId) {
        mAccountGroupId = groupId;
        mAccountId = accountId;
    }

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
