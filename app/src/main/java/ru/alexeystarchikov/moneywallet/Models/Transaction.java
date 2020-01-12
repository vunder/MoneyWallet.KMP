package ru.alexeystarchikov.moneywallet.Models;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;
import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.Date;

@Entity(tableName = "Transaction",
        indices = {
                @Index(name = "TransactionReceiverIndex", value = "ReceiverReceiverID"),
                @Index(name = "TransactionAccountIndex", value = "AccountAccountID"),
                @Index(name = "TransactionCategoryIndex", value = "CategoryCategoryID"),
                @Index(name = "TransactionProjectIndex", value = "ProjectProjectID"),
                @Index(name = "TransactionOtherTransactionIndex", value = "OtherTransactionTransactionID")
        }
)
@TypeConverters({DateTypeConverter.class, BigDecimalTypeConverter.class})
public final class Transaction {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "TransactionID")
    private int mId;

    @ColumnInfo(name = "ReceiverReceiverID")
    private Integer mReceiverId;

    @ColumnInfo(name = "Date", index = true)
    @NonNull
    private Date mDate;

    @ColumnInfo(name = "AccountAccountID")
    private int mAccountId;

    @ColumnInfo(name = "Amount")
    @NonNull
    private BigDecimal mAmount;

    @ColumnInfo(name = "CategoryCategoryID")
    private Integer mCategoryId = null;

    @ColumnInfo(name = "ProjectProjectID")
    private Integer mProjectId = null;

    @ColumnInfo(name = "IsConfirmed")
    private boolean mConfirmed;

    @ColumnInfo(name = "Number")
    private String mNumber;

    @ColumnInfo(name = "Memo")
    private String mMemo;

    @ColumnInfo(name = "Contact")
    private String mContact;

    @ColumnInfo(name = "OtherTransactionTransactionID")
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

    public void setReceiverId(Integer receiverId) {
        mReceiverId = receiverId;
    }

    @NonNull
    public Date getDate() {
        return mDate;
    }

    public void setDate(@NonNull Date date) {
        mDate = date;
    }

    public int getAccountId() {
        return mAccountId;
    }

    public void setAccountId(int accountId) {
        mAccountId = accountId;
    }

    @NonNull
    public BigDecimal getAmount() {
        return mAmount;
    }

    public void setAmount(@NonNull BigDecimal amount) {
        mAmount = amount;
    }

    public Integer getCategoryId() {
        return mCategoryId;
    }

    public void setCategoryId(Integer categoryId) {
        mCategoryId = categoryId;
    }

    public Integer getProjectId() {
        return mProjectId;
    }

    public void setProjectId(Integer projectId) {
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

    public Integer getOtherTransactionId() {
        return mOtherTransactionId;
    }

    public void setOtherTransactionId(Integer otherTransactionId) {
        mOtherTransactionId = otherTransactionId;
    }

    @Override
    public boolean equals(Object obj) {
        if (super.equals(obj))
            return true;

        Transaction other = (Transaction) obj;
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