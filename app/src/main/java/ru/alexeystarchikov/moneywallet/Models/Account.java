package ru.alexeystarchikov.moneywallet.Models;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;

import ru.alexeystarchikov.moneywallet.BigDecimalUtils;
import ru.alexeystarchikov.moneywallet.StringUtils;

import java.math.BigDecimal;
import java.util.Objects;

@Entity(tableName = "Account",
        indices = {@Index(name = "AccountCurrencyIndex", value = "CurrencyCurrencyID")}
)
@TypeConverters({AccountTypeTypeConverter.class, BigDecimalTypeConverter.class})
public class Account implements Parcelable {
    public static final String CREDIT_LIMIT_INFO = "CreditLimit";
    public static final String OVERDRAFT_INFO = "Overdraft";
    public static final String INTEREST_RATE_INFO = "InterestRate";

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "AccountID")
    private int mId;
    @ColumnInfo(name = "Name")
    @NonNull
    private String mName;
    @ColumnInfo(name = "Type")
    @NonNull
    private AccountType mType;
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

    public Account(@NonNull String name, @NonNull AccountType type, Currency currency) {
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

    @NonNull
    public String getName() {
        return mName;
    }

    public void setName(@NonNull String name) {
        mName = name;
    }

    @NonNull
    public AccountType getType() {
        return mType;
    }

    public void setType(@NonNull AccountType type) {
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
                !StringUtils.textChanged(mName, other.mName) &&
                !StringUtils.textChanged(mDescription, other.mDescription) &&
                !BigDecimalUtils.valueChanged(mBalance, other.mBalance);
    }

    private Account(Parcel in) {
        mId = in.readInt();
        mName = Objects.requireNonNull(in.readString());
        mType = AccountType.fromInt(in.readInt());
        mCurrencyId = in.readInt();
        mDescription = in.readString();
        mOpen = in.readByte() == 1;
        if (in.readByte() == 1) {
            in.readByteArray(mImage);
        }
        mAdditioanlInfo = in.readString();
        mBalance = (BigDecimal) in.readSerializable();
        mConsiderBalance = in.readByte() == 1;
    }

    public static final Parcelable.Creator<Account> CREATOR = new Parcelable.Creator<Account>() {
        @Override
        public Account createFromParcel(Parcel in) {
            return new Account(in);
        }

        @Override
        public Account[] newArray(int size) {
            return new Account[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int flags) {
        parcel.writeInt(mId);
        parcel.writeString(mName);
        parcel.writeInt(mType.getInt());
        parcel.writeInt(mCurrencyId);
        parcel.writeString(mDescription);
        parcel.writeByte(mOpen ? (byte) 1 : 0);
        parcel.writeByte(mImage != null && mImage.length > 0 ? (byte) 1 : 0);
        if (mImage != null && mImage.length > 0) {
            parcel.writeByteArray(mImage);
        }
        parcel.writeString(mAdditioanlInfo);
        parcel.writeSerializable(mBalance);
        parcel.writeByte(mConsiderBalance ? (byte) 1 : 0);
    }
}
