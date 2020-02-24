package ru.alexeystarchikov.moneywallet.Models;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "BudgetCategory",
        indices = {
                @Index(name = "BudgetCategoryBudgetIndex", value = "ParentBudgetBudgetID"),
                @Index(name = "BudgetCategoryCategoryIndex", value = "CategoryCategoryID")
        }
)
public class BudgetCategory {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "BudgetCategoryID")
    private int mId;
    @ColumnInfo(name = "ParentBudgetBudgetID")
    private int mBudgetId;
    @ColumnInfo(name = "CategoryCategoryID")
    private int mCategoryId;

    public BudgetCategory() {

    }

    @Ignore
    public BudgetCategory(int categoryId, int budgetId) {
        mCategoryId = categoryId;
        mBudgetId = budgetId;
    }

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

    public int getBudgetId() {
        return mBudgetId;
    }

    public void setBudgetId(int budgetId) {
        mBudgetId = budgetId;
    }

    public int getCategoryId() {
        return mCategoryId;
    }

    public void setCategoryId(int categoryId) {
        mCategoryId = categoryId;
    }

}
