package ru.alexeystarchikov.moneywallet.Models;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;

import java.util.Date;

@Entity(tableName = "Version")
@TypeConverters({ DateTypeConverter.class })
public class Version {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "VersionID")
    private int mId;

    @ColumnInfo(name = "Date")
    @NonNull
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

    @NonNull
    public Date getDate() {
        return mDate;
    }

    public void setDate(@NonNull Date date) {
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
