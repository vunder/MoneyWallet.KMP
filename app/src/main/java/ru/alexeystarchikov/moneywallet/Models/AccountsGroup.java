package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.PrimaryKey;

/**
 * Created by alexe on 03.09.2017.
 */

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
