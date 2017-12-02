package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.ForeignKey;
import android.arch.persistence.room.PrimaryKey;
import android.arch.persistence.room.TypeConverters;
import android.support.annotation.Nullable;

import java.math.BigDecimal;

/**
 * Created by alexe on 27.08.2017.
 */

@Entity(tableName = "Split")
@TypeConverters({ BigDecimalTypeConverter.class })
public class Split {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "SplitID")
    private int mId;
    @ColumnInfo(name = "Amount")
    private BigDecimal mAmount;
    @ColumnInfo(name = "ProjectProjectID")
    @Nullable
    private Integer mProjectId;
    @ColumnInfo(name = "CategoryCategoryID")
    @Nullable
    private Integer mCategoryId;
    @ColumnInfo(name = "Memo")
    @Nullable
    private String mMemo;
    @ColumnInfo(name = "ParentTransactionTransactionID")
    private int mTransactionId;

    public Split() {
        mAmount = BigDecimal.ZERO;
    }

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

    public BigDecimal getAmount() {
        return mAmount;
    }

    public void setAmount(BigDecimal amount) {
        mAmount = amount;
    }

    public Integer getProjectId() {
        return mProjectId;
    }

    public void setProjectId(@Nullable Integer projectId) {
        mProjectId = projectId;
    }

    public Integer getCategoryId() {
        return mCategoryId;
    }

    public void setCategoryId(@Nullable Integer categoryId) {
        mCategoryId = categoryId;
    }

    public String getMemo() {
        return mMemo;
    }

    public void setMemo(@Nullable String memo) {
        mMemo = memo;
    }

    public int getTransactionId() {
        return mTransactionId;
    }

    public void setTransactionId(int transactionId) {
        mTransactionId = transactionId;
    }

}
