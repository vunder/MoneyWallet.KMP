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
    @Nullable
    private Date mDate = new Date();
    @ColumnInfo(name = "Rate")
    @Nullable
    private Double mRate;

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

    public CurrencyRate(@Nullable Date date, @Nullable Double rate, @Nullable Currency currency) {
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

    @Nullable
    public Date getDate() {
        return mDate;
    }

    public void setDate(@Nullable Date date) {
        mDate = date;
    }

    @Nullable
    public Double getRate() {
        return mRate;
    }

    public void setRate(@Nullable Double rate) {
        mRate = rate;
    }

}
