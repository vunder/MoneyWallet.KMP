package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.ForeignKey;
import android.arch.persistence.room.PrimaryKey;
import android.support.annotation.Nullable;

/**
 * Created by alexe on 27.08.2017.
 */

@Entity
public class Category {

    @PrimaryKey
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
    @ForeignKey(
            entity = Category.class,
            parentColumns = "CategoryID",
            childColumns = "ParentCategoryCategoryID"
    )
    @ColumnInfo(name = "ParentCategoryCategoryID")
    @Nullable
    private Integer mParentId;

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
}
