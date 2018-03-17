package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.Ignore;
import android.arch.persistence.room.PrimaryKey;
import android.support.annotation.Nullable;

@Entity(tableName = "Category")
public class Category {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "CategoryID")
    private int mId;
    @ColumnInfo(name = "Name")
    private String mName;
    @ColumnInfo(name = "FullName")
    private String mFullName;
    @ColumnInfo(name = "Description")
    @Nullable
    private String mDescription;
    @ColumnInfo(name = "IsIncome")
    private boolean mIncome;
    @ColumnInfo(name = "ParentCategoryCategoryID")
    @Nullable
    private Integer mParentId;

    public Category() {}

	@Ignore
    public Category(String name, boolean income, @Nullable Category parent) {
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

    public String getName() {
        return mName;
    }

    public void setName(String name) {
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

}
