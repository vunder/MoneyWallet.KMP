package ru.alexeystarchikov.moneywallet.Models;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "AccountsGroup")
public class AccountsGroup {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "AccountsGroupID")
    private int mId;
    @ColumnInfo(name = "Name")
    private String mName;

    public int getId() {
        return mId;
    }

    public void setId(int mId) {
        this.mId = mId;
    }

    public String getName() {
        return mName;
    }

    public void setName(String mName) {
        this.mName = mName;
    }

}
