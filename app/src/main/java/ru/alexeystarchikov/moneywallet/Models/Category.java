package ru.alexeystarchikov.moneywallet.Models;

/**
 * Created by alexe on 27.08.2017.
 */

public class Category {

    private int mId;
    private String mName;
    private String mFullName;
    private String mDescription;
    private boolean mIncome;
    private int mParentId;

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

    public void setDescription(String description) {
        mDescription = description;
    }

    public boolean isIncome() {
        return mIncome;
    }

    public void setIncome(boolean income) {
        mIncome = income;
    }

    public int getParentId() {
        return mParentId;
    }

    public void setParentId(int parentId) {
        mParentId = parentId;
    }
}
