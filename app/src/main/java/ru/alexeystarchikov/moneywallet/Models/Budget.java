package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.PrimaryKey;
import android.arch.persistence.room.TypeConverters;
import android.support.annotation.Nullable;

import java.math.BigDecimal;
import java.util.Date;

/**
 * Created by alexe on 03.09.2017.
 */

@Entity(tableName = "Budget")
@TypeConverters({ DateTypeConverter.class, BudgetTypeTypeConverter.class, BigDecimalTypeConverter.class })
public class Budget {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "BudgetID")
    private int mId;
    @ColumnInfo(name = "Name")
    private String mName;
    @ColumnInfo(name = "Type")
    private BudgetType mType;
    @ColumnInfo(name = "AmountLimit")
    private BigDecimal mLimit;
    @ColumnInfo(name = "Balance")
    @Nullable
    private BigDecimal mBalance;
    @ColumnInfo (name = "BalanceLastUpdate")
    @Nullable
    private Date mLastUpdate;
    @ColumnInfo(name = "StartDate")
    @Nullable
    private Integer mStartDate;
    @ColumnInfo(name = "EndDate")
    @Nullable
    private Integer mEndDate;

    public Budget() {
        mType = BudgetType.Monthly;
        mLimit = BigDecimal.ZERO;
    }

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

    public BudgetType getType() {
        return mType;
    }

    public void setType(BudgetType type) {
        mType = type;
    }

    public BigDecimal getLimit() {
        return mLimit;
    }

    public void setLimit(BigDecimal limit) {
        mLimit = limit;
    }

    @Nullable
    public BigDecimal getBalance() {
        return mBalance;
    }

    public void setBalance(@Nullable BigDecimal balance) {
        mBalance = balance;
    }

    @Nullable
    public Date getLastUpdate() {
        return mLastUpdate;
    }

    public void setLastUpdate(@Nullable Date lastUpdate) {
        mLastUpdate = lastUpdate;
    }

    @Nullable
    public Integer getStartDate() {
        return mStartDate;
    }

    public void setStartDate(@Nullable Integer startDate) {
        mStartDate = startDate;
    }

    @Nullable
    public Integer getEndDate() {
        return mEndDate;
    }

    public void setEndDate(@Nullable Integer endDate) {
        mEndDate = endDate;
    }

}
