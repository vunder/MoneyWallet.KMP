package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.ForeignKey;
import android.arch.persistence.room.PrimaryKey;
import android.support.annotation.Nullable;

import java.util.Date;

/**
 * Created by alexe on 23.08.2017.
 */

@Entity(foreignKeys = @ForeignKey(
        entity = Currency.class,
        parentColumns = "CurrencyID",
        childColumns = "ParentCurrencyCurrencyID"
))
public final class CurrencyRate {
    @PrimaryKey
    @ColumnInfo(name = "RateID")
    private int mId;
    @ColumnInfo(name = "ParentCurrencyCurrencyID")
    private int mParentCurrencyId;
    @ColumnInfo(name = "Date")
    private Date mDate = new Date();
    @ColumnInfo(name = "Rate")
    private double mRate;

    public CurrencyRate() {}

    public CurrencyRate(@Nullable Currency currency) {
        if (currency != null) {
            mParentCurrencyId = currency.getId();
        }
    }

    public CurrencyRate(double rate, @Nullable Currency currency) {
        this(currency);
        mRate = rate;
    }

    public CurrencyRate(Date date, double rate, @Nullable Currency currency) {
        this(currency);
        mDate = date;
        mRate = rate;
    }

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
