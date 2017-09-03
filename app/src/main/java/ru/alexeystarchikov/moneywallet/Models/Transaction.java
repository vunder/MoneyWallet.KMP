package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.ForeignKey;
import android.arch.persistence.room.PrimaryKey;

import java.math.BigDecimal;
import java.util.Date;
import java.util.NavigableMap;

@Entity
public final class Transaction {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "TransactionID")
    private int mId;
    @ColumnInfo(name = "ReceiverReceiverID")
    private int mReceiverId;
    @ColumnInfo(name = "Date", index = true)
    private Date mDate;
    @ColumnInfo(name = "AccountAccountID")
    private int mAccountId;
    @ColumnInfo(name = "Amount")
    private BigDecimal mAmount;
    @ColumnInfo(name = "CategoryCategoryID")
    private int mCategoryId;
    @ColumnInfo(name = "ProjectProjectID")
    private  int mProjectId;
    @ColumnInfo(name = "IsConfirmed")
    private boolean mConfirmed;
    @ColumnInfo(name = "Number")
    private String mNumber;
    @ColumnInfo(name = "Memo")
    private String mMemo;
    @ColumnInfo(name = "Contact")
    private String mContact;
    @ColumnInfo(name = "OtherTransactionTransactionID")
    private int mOtherTransactionId;

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

    public int getReceiverId() {
        return mReceiverId;
    }

    public void setReceiverId(int receiverId) {
        mReceiverId = receiverId;
    }

    public Date getDate() {
        return mDate;
    }

    public void setDate(Date date) {
        mDate = date;
    }

    public int getAccountId() {
        return mAccountId;
    }

    public void setAccountId(int accountId) {
        mAccountId = accountId;
    }

    public BigDecimal getAmount() {
        return mAmount;
    }

    public void setAmount(BigDecimal amount) {
        mAmount = amount;
    }

    public int getCategoryId() {
        return mCategoryId;
    }

    public void setCategoryId(int categoryId) {
        mCategoryId = categoryId;
    }

    public int getProjectId() {
        return mProjectId;
    }

    public void setProjectId(int projectId) {
        mProjectId = projectId;
    }

    public boolean isConfirmed() {
        return mConfirmed;
    }

    public void setConfirmed(boolean confirmed) {
        mConfirmed = confirmed;
    }

    public String getNumber() {
        return mNumber;
    }

    public void setNumber(String number) {
        mNumber = number;
    }

    public String getMemo() {
        return mMemo;
    }

    public void setMemo(String memo) {
        mMemo = memo;
    }

    public String getContact() {
        return mContact;
    }

    public void setContact(String contact) {
        mContact = contact;
    }

    public int getOtherTransactionId() {
        return mOtherTransactionId;
    }

    public void setOtherTransactionId(int otherTransactionId) {
        mOtherTransactionId = otherTransactionId;
    }

}