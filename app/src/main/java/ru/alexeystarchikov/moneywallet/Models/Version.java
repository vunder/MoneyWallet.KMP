package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.PrimaryKey;
import android.arch.persistence.room.TypeConverters;

import java.util.Date;

/**
 * Created by alexe on 27.08.2017.
 */

//@Entity(tableName = "Version")
@TypeConverters({ DateTypeConverter.class })
public class Version {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "VersionID")
    private int mId;
    @ColumnInfo(name = "Date")
    private Date mDate;
    @ColumnInfo(name = "VersionMajor")
    private int mVersionMajor;
    @ColumnInfo(name = "VersionMinor")
    private int mVersionMinor;

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

    public Date getDate() {
        return mDate;
    }

    public void setDate(Date date) {
        mDate = date;
    }

    public int getVersionMajor() {
        return mVersionMajor;
    }

    public void setVersionMajor(int versionMajor) {
        mVersionMajor = versionMajor;
    }

    public int getVersionMinor() {
        return mVersionMinor;
    }

    public void setVersionMinor(int versionMinor) {
        mVersionMinor = versionMinor;
    }

}
