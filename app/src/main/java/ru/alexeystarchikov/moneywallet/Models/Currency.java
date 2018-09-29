package ru.alexeystarchikov.moneywallet.Models;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;
import ru.alexeystarchikov.moneywallet.Utils;

@Entity(tableName = "Currency")
public final class Currency {
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "CurrencyID")
    private int mId;
    @ColumnInfo(name = "Name")
    private String mName;
    @ColumnInfo(name = "ISOCode")
    private String mISOCode;
    @ColumnInfo(name = "Suffix")
    private String mSuffix;
    @ColumnInfo(name = "IsPrefix")
    private boolean mPrefix;
    @ColumnInfo(name = "Digits")
    private int mDigits;
    @ColumnInfo(name = "IsMain")
    private boolean mMain = false;
    @Ignore
    private List<CurrencyRate> mRates = new ArrayList<>();

    public Currency() {
        mDigits = 2;
    }

    public Currency(String name, String suffix, int digits, String isoCode, boolean prefix, boolean main) {
        this.mName = name;
        this.mSuffix = suffix;
        this.mDigits = digits;
        this.mISOCode = isoCode;
        this.mPrefix = prefix;
        this.mMain = main;
    }

    public String amountToText(BigDecimal amount) {
        return amountToText(amount, true);
    }

    public String amountToText(BigDecimal amount, boolean addSuffix) {
        if (amount == null) {
            amount = BigDecimal.ZERO;
        }
        StringBuilder stringAmount = new StringBuilder(
                NumberFormat.getInstance().format(
                        amount.setScale(getDigits(),
                        RoundingMode.HALF_EVEN)
                )
        );
        if (addSuffix) {
            if (isPrefix()) {
                stringAmount.insert(0, getSuffix());
            } else {
                stringAmount.append(getSuffix());
            }
        }
        return stringAmount.toString();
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

    public String getISOCode() {
        return mISOCode;
    }

    public void setISOCode(String ISOCode) {
        mISOCode = ISOCode;
    }

    public String getSuffix() {
        return mSuffix;
    }

    public void setSuffix(String suffix) {
        mSuffix = suffix;
    }

    public boolean isPrefix() {
        return mPrefix;
    }

    public void setPrefix(boolean prefix) {
        mPrefix = prefix;
    }

    public int getDigits() {
        return mDigits;
    }

    public void setDigits(int digits) {
        mDigits = digits;
    }

    public boolean isMain() {
        return mMain;
    }

    public void setMain(boolean main) {
        mMain = main;
    }

    public void setExchangeRate(double rate) {
        mRates.add(new CurrencyRate(rate, this));
    }

    public List<CurrencyRate> getRates() {
        return mRates;
    }

    public boolean isValid() {
        return !Utils.isEmpty(mName) &&
                !Utils.isEmpty(mISOCode) &&
                !Utils.isEmpty(mSuffix);
    }

    public static final class CurrencyBuilder {
        private final Currency mCurrency;

        public CurrencyBuilder() {
            mCurrency = new Currency();
        }

        public CurrencyBuilder setName(String value) {
            mCurrency.setName(value);
            return this;
        }

        public CurrencyBuilder setISOCode(String value) {
            mCurrency.setISOCode(value);
            return this;
        }

        public CurrencyBuilder setSuffix(String value) {
            mCurrency.setSuffix(value);
            return this;
        }

        public CurrencyBuilder setPrefix(boolean value) {
            mCurrency.setPrefix(value);
            return this;
        }

        public CurrencyBuilder setDigits(int value) {
            mCurrency.setDigits(value);
            return this;
        }

        public CurrencyBuilder setMain(boolean value) {
            mCurrency.setMain(value);
            return this;
        }

        public Currency build() {
            return mCurrency;
        }
    }

}
