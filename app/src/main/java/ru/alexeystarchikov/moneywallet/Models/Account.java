package ru.alexeystarchikov.moneywallet.Models;

import java.math.BigDecimal;

/**
 * Created by alexe on 26.08.2017.
 */

public class Account {

    private int mId;
    private String mName;
    private AccountType mType;
    private int mCurrencyId;
    private String mDescription;
    private boolean mOpen;
    private byte[] mImage;
    private String mAdditioanlInfo;
    private BigDecimal mBalance;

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

    public AccountType getType() {
        return mType;
    }

    public void setType(AccountType type) {
        mType = type;
    }

    public int getCurrencyId() {
        return mCurrencyId;
    }

    public void setCurrencyId(int currencyId) {
        mCurrencyId = currencyId;
    }

    public String getDescription() {
        return mDescription;
    }

    public void setDescription(String description) {
        mDescription = description;
    }

    public boolean isOpen() {
        return mOpen;
    }

    public void setOpen(boolean open) {
        mOpen = open;
    }

    public byte[] getImage() {
        return mImage;
    }

    public void setImage(byte[] image) {
        mImage = image;
    }

    public String getAdditioanlInfo() {
        return mAdditioanlInfo;
    }

    public void setAdditioanlInfo(String additioanlInfo) {
        mAdditioanlInfo = additioanlInfo;
    }

    public BigDecimal getBalance() {
        return mBalance;
    }

    public void setBalance(BigDecimal balance) {
        mBalance = balance;
    }
}
