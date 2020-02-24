package ru.alexeystarchikov.moneywallet.Models;

import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "BudgetProject",
        indices = {
                @Index(name = "BudgetProjectBudgetIndex", value = "ParentBudgetBudgetID"),
                @Index(name = "BudgetProjectProjectIndex", value = "ProjectProjectID")
        }
)
public class BudgetProject {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "BudgetProjectID")
    private int mId;
    @ColumnInfo(name = "ParentBudgetBudgetID")
    private int mBudgetId;
    @ColumnInfo(name = "ProjectProjectID")
    @Nullable
    private Integer mProjectId;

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

    @Nullable
    public Integer getProjectId() {
        return mProjectId;
    }

    public void setProjectId(@Nullable Integer projectId) {
        mProjectId = projectId;
    }

}
