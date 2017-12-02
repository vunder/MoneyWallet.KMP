package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.PrimaryKey;
import android.arch.persistence.room.TypeConverters;
import android.os.Parcel;
import android.os.Parcelable;
import android.support.annotation.Nullable;

import java.math.BigDecimal;

/**
 * Created by alexe on 27.08.2017.
 */

@Entity(tableName = "Split")
@TypeConverters({ BigDecimalTypeConverter.class })
public class Split implements Parcelable {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "SplitID")
    private int mId;
    @ColumnInfo(name = "Amount")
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

    public BigDecimal getAmount() {
        return mAmount;
    }

    public void setAmount(BigDecimal amount) {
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
}
