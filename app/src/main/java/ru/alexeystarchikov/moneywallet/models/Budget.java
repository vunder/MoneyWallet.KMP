package ru.alexeystarchikov.moneywallet.models;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;
import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.util.Date;

@Entity(tableName = "Budget")
@TypeConverters({ DateTypeConverter.class, BudgetTypeTypeConverter.class, BigDecimalTypeConverter.class })
public class Budget {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "BudgetID")
    private int mId;
    @ColumnInfo(name = "Name")
    @NonNull
    private String mName;
    @ColumnInfo(name = "Type")
    @NonNull
    private BudgetType mType;
    @ColumnInfo(name = "AmountLimit")
    @NonNull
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

    @NonNull
    public String getName() {
        return mName;
    }

    public void setName(@NonNull String name) {
        mName = name;
    }

    @NonNull
    public BudgetType getType() {
        return mType;
    }

    public void setType(@NonNull BudgetType type) {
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
