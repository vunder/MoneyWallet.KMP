package ru.alexeystarchikov.moneywallet.Models;

import java.util.Date;

/**
 * Created by alexe on 27.08.2017.
 */

public class Version {
    private int mId;
    private Date mDate;
    private int mVersionMajor;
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
