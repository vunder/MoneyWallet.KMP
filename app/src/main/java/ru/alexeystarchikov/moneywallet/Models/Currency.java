package ru.alexeystarchikov.moneywallet.Models;

/**
 * Created by alexe on 23.08.2017.
 */

public final class Currency {
    private int mId;
    private String mName;
    private String mISOCode;
    private String mSuffix;
    private boolean mPrefix;
    private int mDigits;
    private boolean mMain = false;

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

    public String getISOCode() {
        return mISOCode;
    }

    public void setISOCode(String ISOCode) {
        mISOCode = ISOCode;
    }

    public String getSuffix() {
        return mSuffix;
    }

    public void setSuffix(String suffix) {
        mSuffix = suffix;
    }

    public boolean isPrefix() {
        return mPrefix;
    }

    public void setPrefix(boolean prefix) {
        mPrefix = prefix;
    }

    public int getDigits() {
        return mDigits;
    }

    public void setDigits(int digits) {
        mDigits = digits;
    }

    public boolean isMain() {
        return mMain;
    }

    public void setMain(boolean main) {
        mMain = main;
    }
}
