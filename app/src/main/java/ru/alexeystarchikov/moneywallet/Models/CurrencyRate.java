package ru.alexeystarchikov.moneywallet.Models;

import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;

import java.util.Date;

@Entity(tableName = "CurrencyRate",
        indices = {@Index(name = "CurrencyRateIndex", value = "ParentCurrencyCurrencyID")}
)
@TypeConverters({DateTypeConverter.class})
public final class CurrencyRate {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "RateID")
    private int mId;
    @ColumnInfo(name = "ParentCurrencyCurrencyID")
    @Nullable
    private Integer mParentCurrencyId;
    @ColumnInfo(name = "Date")
    private Date mDate = new Date();
    @ColumnInfo(name = "Rate")
    private double mRate;

    public CurrencyRate() {
    }

    private CurrencyRate(@Nullable Currency currency) {
        if (currency != null) {
            mParentCurrencyId = currency.getId();
        }
    }

    CurrencyRate(double rate, @Nullable Currency currency) {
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

    @Nullable
    public Integer getParentCurrencyId() {
        return mParentCurrencyId;
    }

    public void setParentCurrencyId(@Nullable Integer parentCurrencyId) {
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
