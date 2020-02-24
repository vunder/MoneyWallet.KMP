package ru.alexeystarchikov.moneywallet.Models;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import androidx.annotation.Nullable;

@Entity(tableName = "Category",
        indices = {@Index(name = "CategoryIndex", value = "ParentCategoryCategoryID")}
)
public class Category implements Parcelable {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "CategoryID")
    private int mId;

    @ColumnInfo(name = "IsIncome")
    private boolean mIncome;

    @ColumnInfo(name = "Description")
    @Nullable
    private String mDescription;

    @ColumnInfo(name = "FullName")
    private String mFullName;

    @ColumnInfo(name = "ParentCategoryCategoryID")
    @Nullable
    private Integer mParentId;

    @ColumnInfo(name = "Name")
    @NonNull
    private String mName;

    public Category() {
    }

    @Ignore
    public Category(@NonNull String name, boolean income, @Nullable Category parent) {
        this.mName = name;
        this.mIncome = income;
        this.mParentId = parent != null ? parent.getId() : null;
        if (parent == null) {
            this.mFullName = name;
        } else {
            this.mFullName = parent.getFullName() + ":" + name;
        }
    }

    @Ignore
    public Category(String name, boolean income) {
        this(name, income, null);
    }

    @Ignore
    public Category(String name) {
        this(name, false, null);
    }

    @Ignore
    public Category(String name, @Nullable Category parent) {
        this(name, false, parent);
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

    public String getFullName() {
        return mFullName;
    }

    public void setFullName(String fullName) {
        mFullName = fullName;
    }

    @Nullable
    public String getDescription() {
        return mDescription;
    }

    public void setDescription(@Nullable String description) {
        mDescription = description;
    }

    public boolean isIncome() {
        return mIncome;
    }

    public void setIncome(boolean income) {
        mIncome = income;
    }

    @Nullable
    public Integer getParentId() {
        return mParentId;
    }

    public void setParentId(@Nullable Integer parentId) {
        mParentId = parentId;
    }

    public void setParent(@Nullable Category category) {
        if (category != null)
            mParentId = category.getId();
        else
            mParentId = null;
    }

    @Override
    public boolean equals(Object obj) {
        if (super.equals(obj))
            return true;

        Category other = (Category) obj;
        return mId == other.mId;
    }

    private Category(Parcel in) {
        mId = in.readInt();
        mName = in.readString();
        mFullName = in.readString();
        mDescription = in.readString();
        mIncome = in.readByte() == 1;
        mParentId = (Integer) in.readSerializable();
    }

    public static final Creator<Category> CREATOR = new Creator<Category>() {
        @Override
        public Category createFromParcel(Parcel in) {
            return new Category(in);
        }

        @Override
        public Category[] newArray(int size) {
            return new Category[size];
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
        parcel.writeString(mFullName);
        parcel.writeString(mDescription);
        parcel.writeByte(mIncome ? (byte) 1 : 0);
        parcel.writeSerializable(mParentId);
    }
}
