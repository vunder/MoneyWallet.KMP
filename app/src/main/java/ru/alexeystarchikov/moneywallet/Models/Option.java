package ru.alexeystarchikov.moneywallet.Models;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Created by alexe on 27.08.2017.
 */

@Entity(tableName = "Option")
public class Option {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "OptionID")
    private int mId;

    @ColumnInfo(name = "Name")
    @NonNull
    private String mName;

    @ColumnInfo(name = "Value")
    private String mValue;

    public Option() {
    }

    public Option(@NonNull String name, String value) {
        mName = name;
        mValue = value;
    }

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

    @NonNull
    public String getName() {
        return mName;
    }

    public void setName(@NonNull String name) {
        mName = name;
    }

    public String getValue() {
        return mValue;
    }

    public void setValue(String value) {
        mValue = value;
    }
}
