package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.PrimaryKey;
import android.arch.persistence.room.TypeConverters;
import android.support.annotation.Nullable;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.Date;

@Entity(tableName = "Transaction")
@TypeConverters({ DateTypeConverter.class, BigDecimalTypeConverter.class })
public final class Transaction {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "TransactionID")
    private int mId;
    @ColumnInfo(name = "ReceiverReceiverID")
    @Nullable
    private Integer mReceiverId;
    @ColumnInfo(name = "Date", index = true)
    private Date mDate;
    @ColumnInfo(name = "AccountAccountID")
    private int mAccountId;
    @ColumnInfo(name = "Amount")
    private BigDecimal mAmount;
    @ColumnInfo(name = "CategoryCategoryID")
    @Nullable
    private Integer mCategoryId = null;
    @ColumnInfo(name = "ProjectProjectID")
    @Nullable
    private Integer mProjectId = null;
    @ColumnInfo(name = "IsConfirmed")
    private boolean mConfirmed;
    @ColumnInfo(name = "Number")
    @Nullable
    private String mNumber;
    @ColumnInfo(name = "Memo")
    @Nullable
    private String mMemo;
    @ColumnInfo(name = "Contact")
    @Nullable
    private String mContact;
    @ColumnInfo(name = "OtherTransactionTransactionID")
    @Nullable
    private Integer mOtherTransactionId = null;

    public Transaction() {
        mDate = Calendar.getInstance().getTime();
        mAmount = BigDecimal.ZERO;
    }

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

    public Integer getReceiverId() {
        return mReceiverId;
    }

    public void setReceiverId(@Nullable Integer receiverId) {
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

    public Integer getCategoryId() {
        return mCategoryId;
    }

    public void setCategoryId(@Nullable Integer categoryId) {
        mCategoryId = categoryId;
    }

    public Integer getProjectId() {
        return mProjectId;
    }

    public void setProjectId(@Nullable Integer projectId) {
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

    public void setNumber(@Nullable String number) {
        mNumber = number;
    }

    public String getMemo() {
        return mMemo;
    }

    public void setMemo(@Nullable String memo) {
        mMemo = memo;
    }

    public String getContact() {
        return mContact;
    }

    public void setContact(@Nullable String contact) {
        mContact = contact;
    }

    public Integer getOtherTransactionId() {
        return mOtherTransactionId;
    }

    public void setOtherTransactionId(@Nullable Integer otherTransactionId) {
        mOtherTransactionId = otherTransactionId;
    }

    @Override
    public boolean equals(Object obj) {
        if (super.equals(obj))
            return true;

        Transaction other = (Transaction)obj;
        return (mReceiverId == other.mReceiverId || (mReceiverId != null && mReceiverId.equals(other.mReceiverId))) &&
                mDate.toString().equals(other.mDate.toString()) &&
                mAccountId == other.mAccountId &&
                mAmount.compareTo(other.mAmount) == 0 &&
                (mCategoryId == other.mCategoryId || (mCategoryId != null && mCategoryId.equals(other.mCategoryId))) &&
                (mProjectId == other.mProjectId || (mProjectId != null && mProjectId.equals(other.mProjectId))) &&
                mConfirmed == other.mConfirmed &&
                (mNumber == other.mNumber || (mNumber != null && mNumber.equals(other.mNumber))) &&
                (mMemo == other.mMemo || (mMemo != null && mMemo.equals(other.mMemo))) &&
                (mContact == other.mContact || (mContact != null && mContact.equals(other.mContact))) &&
                (mOtherTransactionId == other.mOtherTransactionId || (mOtherTransactionId != null && mOtherTransactionId.equals(other.mOtherTransactionId)));
    }

}