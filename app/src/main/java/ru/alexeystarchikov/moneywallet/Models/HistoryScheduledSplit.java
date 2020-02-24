package ru.alexeystarchikov.moneywallet.Models;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;
import androidx.annotation.Nullable;

import java.math.BigDecimal;

/**
 * Created by alexe on 03.09.2017.
 */

@Entity(tableName = "HistoryScheduledSplit")
@TypeConverters({ BigDecimalTypeConverter.class })
public class HistoryScheduledSplit {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "HistorySplitID")
    private int mId;

    @ColumnInfo(name = "ParentTransactionHistoryScheduleID")
    private int mParentId;

    @ColumnInfo(name = "CategoryCategoryID")
    @Nullable
    private Integer mCategoryId;

    @ColumnInfo(name = "ProjectProjectID")
    @Nullable
    private Integer mProjectId;

    @ColumnInfo(name = "Amount")
    @NonNull
    private BigDecimal mAmount;

    @ColumnInfo(name = "Memo")
    @Nullable
    private String mMemo;

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

    public int getParentId() {
        return mParentId;
    }

    public void setParentId(int parentId) {
        mParentId = parentId;
    }

    @Nullable
    public Integer getCategoryId() {
        return mCategoryId;
    }

    public void setCategoryId(@Nullable Integer categoryId) {
        mCategoryId = categoryId;
    }

    @Nullable
    public Integer getProjectId() {
        return mProjectId;
    }

    public void setProjectId(@Nullable Integer projectId) {
        mProjectId = projectId;
    }

    @NonNull
    public BigDecimal getAmount() {
        return mAmount;
    }

    public void setAmount(@NonNull BigDecimal amount) {
        mAmount = amount;
    }

    @Nullable
    public String getMemo() {
        return mMemo;
    }

    public void setMemo(@Nullable String memo) {
        mMemo = memo;
    }

}
