package ru.alexeystarchikov.moneywallet.Models;

import java.math.BigDecimal;
import java.util.Date;

public final class Transaction {

    private int mId;
    private int mReceiverId;
    private Date mDate;
    private int mAccountId;
    private BigDecimal mAmount;
    private int mCategoryId;
    private  int mProjectId;
    private boolean mConfirmed;
    private String mNumber;
    private String mMemo;
    private String mContact;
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