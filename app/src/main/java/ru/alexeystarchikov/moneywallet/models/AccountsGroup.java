package ru.alexeystarchikov.moneywallet.models;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "AccountsGroup")
public class AccountsGroup {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "AccountsGroupID")
    private int mId;
    @ColumnInfo(name = "Name")
    @NonNull
    private String mName;

    public int getId() {
        return mId;
    }

    public void setId(int mId) {
        this.mId = mId;
    }

    @NonNull
    public String getName() {
        return mName;
    }

    public void setName(@NonNull String mName) {
        this.mName = mName;
    }

}
