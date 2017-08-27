package ru.alexeystarchikov.moneywallet.Models;

import java.util.Date;

/**
 * Created by alexe on 27.08.2017.
 */

public class VersionChange {
    private int mId;
    private String mLanguage;
    private int mVersionMajor;
    private int mVersionMinor;
    private int mVersionBuild;
    private int mVersionRelease;
    private Date mDate;
    private VersionChangeTypeEnum mVersionChangeType;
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

    public void setLanguage(String language) {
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
