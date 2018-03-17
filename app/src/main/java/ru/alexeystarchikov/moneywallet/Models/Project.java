package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.Ignore;
import android.arch.persistence.room.PrimaryKey;
import android.support.annotation.Nullable;

@Entity(tableName = "Project")
public class Project {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "ProjectID")
    private int mId;
    @ColumnInfo(name = "Name")
    private String mName;
    @ColumnInfo(name = "FullName")
    private String mFullName;
    @ColumnInfo(name = "Description")
    @Nullable
    private String mDescription;
    @ColumnInfo(name = "ParentProjectProjectID")
    @Nullable
    private Integer mParentId;

    public Project() {}

	@Ignore
    public Project(String name, @Nullable Project parent) {
        this.mName = name;
        this.mParentId = parent != null ? parent.getId() : null;
        if (parent == null) {
            this.mFullName = name;
        } else {
            this.mFullName = parent.getFullName() + ":" + name;
        }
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

    @Nullable
    public Integer getParentId() {
        return mParentId;
    }

    public void setParentId(@Nullable Integer parentId) {
        mParentId = parentId;
    }

    public void setParent(@Nullable Project project) {
        if (project != null)
            mParentId = project.getId();
        else
            mParentId = null;
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == null)
            return false;

        if (super.equals(obj))
            return true;

        Project other = (Project) obj;
        return mId == other.mId;
    }

}
