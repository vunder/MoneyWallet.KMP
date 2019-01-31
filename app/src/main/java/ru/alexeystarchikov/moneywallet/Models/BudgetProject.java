package ru.alexeystarchikov.moneywallet.Models;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "BudgetProject")
public class BudgetProject {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "BudgetProjectID")
    private int mId;
    @ColumnInfo(name = "ParentBudgetBudgetID")
    private int mBudgetId;
    @ColumnInfo(name = "ProjectProjectID")
    private int mProjectId;

    public BudgetProject() {

    }

    @Ignore
    public BudgetProject(int projectId, int budgetId) {
        mProjectId = projectId;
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

    public int getProjectId() {
        return mProjectId;
    }

    public void setProjectId(int projectId) {
        mProjectId = projectId;
    }

}
