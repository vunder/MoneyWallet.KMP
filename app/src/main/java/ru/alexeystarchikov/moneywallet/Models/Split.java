package ru.alexeystarchikov.moneywallet.Models;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.util.Objects;

import ru.alexeystarchikov.moneywallet.StringUtils;

@Entity(tableName = "Split",
        indices = {
                @Index(name = "SplitTransactionIndex", value = "ParentTransactionTransactionID"),
                @Index(name = "SplitCategoryIndex", value = "CategoryCategoryID"),
                @Index(name = "SplitProjectIndex", value = "ProjectProjectID")
        }
)
@TypeConverters({BigDecimalTypeConverter.class})
public class Split implements Parcelable {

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
    @Nullable
    private String mMemo;

    @ColumnInfo(name = "ParentTransactionTransactionID")
    private int mTransactionId;

    public Split() {
        mAmount = BigDecimal.ZERO;
    }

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

    public Integer getProjectId() {
        return mProjectId;
    }

    public void setProjectId(@Nullable Integer projectId) {
        mProjectId = projectId;
    }

    public Integer getCategoryId() {
        return mCategoryId;
    }

    public void setCategoryId(@Nullable Integer categoryId) {
        mCategoryId = categoryId;
    }

    public String getMemo() {
        return mMemo;
    }

    public void setMemo(@Nullable String memo) {
        mMemo = memo;
    }

    public int getTransactionId() {
        return mTransactionId;
    }

    public void setTransactionId(int transactionId) {
        mTransactionId = transactionId;
    }


    protected Split(Parcel in) {
        mId = in.readInt();
        if (in.readByte() == 0) {
            mProjectId = null;
        } else {
            mProjectId = in.readInt();
        }
        if (in.readByte() == 0) {
            mCategoryId = null;
        } else {
            mCategoryId = in.readInt();
        }
        mMemo = in.readString();
        mTransactionId = in.readInt();
    }

    public static final Creator<Split> CREATOR = new Creator<Split>() {
        @Override
        public Split createFromParcel(Parcel in) {
            return new Split(in);
        }

        @Override
        public Split[] newArray(int size) {
            return new Split[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeInt(mId);
        if (mProjectId == null) {
            parcel.writeByte((byte) 0);
        } else {
            parcel.writeByte((byte) 1);
            parcel.writeInt(mProjectId);
        }
        if (mCategoryId == null) {
            parcel.writeByte((byte) 0);
        } else {
            parcel.writeByte((byte) 1);
            parcel.writeInt(mCategoryId);
        }
        parcel.writeString(mMemo);
        parcel.writeInt(mTransactionId);
    }

    @Override
    public boolean equals(Object obj) {
        if (super.equals(obj))
            return true;

        Split other = (Split) obj;
        return mAmount.compareTo(other.mAmount) == 0 &&
                (Objects.equals(mCategoryId, other.mCategoryId)) &&
                (Objects.equals(mProjectId, other.mProjectId)) &&
                !StringUtils.textChanged(mMemo, other.mMemo);
    }
}
