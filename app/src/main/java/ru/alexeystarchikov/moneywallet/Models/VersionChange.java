package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.PrimaryKey;
import android.arch.persistence.room.TypeConverters;
import android.support.annotation.Nullable;

import java.util.Date;

/**
 * Created by alexe on 27.08.2017.
 */

@Entity(tableName = "VersionChange")
@TypeConverters({ DateTypeConverter.class, VersionChangeTypeEnumTypeConverter.class })
public class VersionChange {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "Id")
    private int mId;
    @ColumnInfo(name = "Language")
    @Nullable
    private String mLanguage;
    @ColumnInfo(name = "VersionMajor")
    private int mVersionMajor;
    @ColumnInfo(name = "VersionMinor")
    private int mVersionMinor;
    @ColumnInfo(name = "VersionBuild")
    private int mVersionBuild;
    @ColumnInfo(name = "VersionRelease")
    private int mVersionRelease;
    @ColumnInfo(name = "Date")
    private Date mDate;
    @ColumnInfo(name = "ChangeType")
    private VersionChangeTypeEnum mVersionChangeType;
    @ColumnInfo(name = "Text")
    private String mText;

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

    public String getLanguage() {
        return mLanguage;
    }

    public void setLanguage(@Nullable String language) {
        mLanguage = language;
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

    public int getVersionBuild() {
        return mVersionBuild;
    }

    public void setVersionBuild(int versionBuild) {
        mVersionBuild = versionBuild;
    }

    public int getVersionRelease() {
        return mVersionRelease;
    }

    public void setVersionRelease(int versionRelease) {
        mVersionRelease = versionRelease;
    }

    public Date getDate() {
        return mDate;
    }

    public void setDate(Date date) {
        mDate = date;
    }

    public VersionChangeTypeEnum getVersionChangeType() {
        return mVersionChangeType;
    }

    public void setVersionChangeType(VersionChangeTypeEnum versionChangeType) {
        mVersionChangeType = versionChangeType;
    }

    public String getText() {
        return mText;
    }

    public void setText(String text) {
        mText = text;
    }

}
