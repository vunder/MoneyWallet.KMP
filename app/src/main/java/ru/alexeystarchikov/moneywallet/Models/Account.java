package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.PrimaryKey;
import android.arch.persistence.room.TypeConverters;
import android.support.annotation.Nullable;

import java.math.BigDecimal;

@Entity(tableName = "Account")
@TypeConverters({ AccountTypeTypeConverter.class, BigDecimalTypeConverter.class })
public class Account {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "AccountID")
    private int mId;
    @ColumnInfo(name = "Name")
    private String mName;
    @ColumnInfo(name = "Type")
    private AccountType mType = AccountType.Cash;
    @ColumnInfo(name = "CurrencyCurrencyID")
    private int mCurrencyId;
    @ColumnInfo(name = "Description")
    @Nullable
    private String mDescription;
    @ColumnInfo(name = "IsOpen")
    private boolean mOpen = true;
    @ColumnInfo(name = "Image")
    @Nullable
    private byte[] mImage;
    @ColumnInfo(name = "AdditionalInfo")
    @Nullable
    private String mAdditioanlInfo;
    @ColumnInfo(name = "Balance")
    private BigDecimal mBalance = null;
    @ColumnInfo(name = "ConsiderBalance")
    private boolean mConsiderBalance = true;

    public Account() {
        mType = AccountType.Cash;
    }

    public Account(String name, AccountType type, Currency currency) {
        this.mName = name;
        this.mType = type;
        this.mCurrencyId = currency.getId();
    }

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

    @Nullable
    public String getDescription() {
        return mDescription;
    }

    public void setDescription(@Nullable String description) {
        mDescription = description;
    }

    public boolean isOpen() {
        return mOpen;
    }

    public void setOpen(boolean open) {
        mOpen = open;
    }

    public boolean hasImage() {
        return mImage != null && mImage.length > 0;
    }

    @Nullable
    public byte[] getImage() {
        return mImage;
    }

    public void setImage(@Nullable byte[] image) {
        mImage = image;
    }

    @Nullable
    public String getAdditioanlInfo() {
        return mAdditioanlInfo;
    }

    public void setAdditioanlInfo(@Nullable String additioanlInfo) {
        mAdditioanlInfo = additioanlInfo;
    }

    public BigDecimal getBalance() {
        return mBalance;
    }

    public void setBalance(BigDecimal balance) {
        mBalance = balance;
    }

    public boolean isConsiderBalance() {
        return mConsiderBalance;
    }

    public void setConsiderBalance(boolean considerBalance) {
        mConsiderBalance = considerBalance;
    }

    @Override
    public boolean equals(Object obj) {
        if (super.equals(obj))
            return true;

        Account other = (Account) obj;
        return mId == other.mId &&
                (mName != other.mName || (mName != null && mName.equals(other.mName))) &&
                (mBalance != other.mBalance || (mBalance != null && mBalance.compareTo(other.mBalance) != 0));
    }

}
