package ru.alexeystarchikov.moneywallet.Models;

import java.util.Date;

/**
 * Created by alexe on 23.08.2017.
 */

public final class CurrencyRate {
    private int mId;
    private int mParentCurrencyId;
    private Date mDate;
    private double mRate;

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

    public int getParentCurrencyId() {
        return mParentCurrencyId;
    }

    public void setParentCurrencyId(int parentCurrencyId) {
        mParentCurrencyId = parentCurrencyId;
    }

    public Date getDate() {
        return mDate;
    }

    public void setDate(Date date) {
        mDate = date;
    }

    public double getRate() {
        return mRate;
    }

    public void setRate(double rate) {
        mRate = rate;
    }
}
