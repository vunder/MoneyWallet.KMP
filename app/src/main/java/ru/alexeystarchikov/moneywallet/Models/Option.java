package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.PrimaryKey;

/**
 * Created by alexe on 27.08.2017.
 */

//@Entity(tableName = "Option")
public class Option {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "OptionID")
    private int mId;
    @ColumnInfo(name = "Name")
    private String mName;
    @ColumnInfo(name = "Value")
    private String mValue;

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

    public String getName() {
        return mName;
    }

    public void setName(String name) {
        mName = name;
    }

    public String getValue() {
        return mValue;
    }

    public void setValue(String value) {
        mValue = value;
    }
}
