package ru.alexeystarchikov.moneywallet.models;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;
import androidx.annotation.Nullable;

import java.math.BigDecimal;

@Entity(tableName = "ScheduledSplit",
        indices = {
                @Index(name = "ScheduledSplitTransactionIndex", value = "ParentTransactionScheduleID"),
                @Index(name = "ScheduledSplitCategoryIndex", value = "CategoryCategoryID"),
                @Index(name = "ScheduledSplitProjectIndex", value = "ProjectProjectID")
        }
)
@TypeConverters({BigDecimalTypeConverter.class})
public class ScheduledSplit {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "SplitID")
    private int mId;

    @ColumnInfo(name = "Amount")
    @NonNull
    private BigDecimal mAmount;

    @ColumnInfo(name = "ProjectProjectID")
    @Nullable
    private Integer mProjectId;

    @ColumnInfo(name = "CategoryCategoryID")
    @Nullable
    private Integer mCategoryId;

    @ColumnInfo(name = "Memo")
    private String mMemo;

    @ColumnInfo(name = "ParentTransactionScheduleID")
    private int mTransactionId;

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

    @NonNull
    public BigDecimal getAmount() {
        return mAmount;
    }

    public void setAmount(@NonNull BigDecimal amount) {
        mAmount = amount;
    }

    @Nullable
    public Integer getProjectId() {
        return mProjectId;
    }

    public void setProjectId(@Nullable Integer projectId) {
        mProjectId = projectId;
    }

    @Nullable
    public Integer getCategoryId() {
        return mCategoryId;
    }

    public void setCategoryId(@Nullable Integer categoryId) {
        mCategoryId = categoryId;
    }

    public String getMemo() {
        return mMemo;
    }

    public void setMemo(String memo) {
        mMemo = memo;
    }

    public int getTransactionId() {
        return mTransactionId;
    }

    public void setTransactionId(int transactionId) {
        mTransactionId = transactionId;
    }

}
