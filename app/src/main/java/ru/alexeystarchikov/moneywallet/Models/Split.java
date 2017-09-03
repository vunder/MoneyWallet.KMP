package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.ForeignKey;
import android.arch.persistence.room.PrimaryKey;

import java.math.BigDecimal;

/**
 * Created by alexe on 27.08.2017.
 */

@Entity
public class Split {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "SplitID")
    private int mId;
    @ColumnInfo(name = "Amount")
    private BigDecimal mAmount;
    @ColumnInfo(name = "ProjectProjectID")
    private int mProjectId;
    @ColumnInfo(name = "CategoryCategoryID")
    private int mCategoryId;
    @ColumnInfo(name = "Memo")
    private String mMemo;
    @ColumnInfo(name = "ParentTransactionTransactionID")
    private int mTransactionId;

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

    public int getProjectId() {
        return mProjectId;
    }

    public void setProjectId(int projectId) {
        mProjectId = projectId;
    }

    public int getCategoryId() {
        return mCategoryId;
    }

    public void setCategoryId(int categoryId) {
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
