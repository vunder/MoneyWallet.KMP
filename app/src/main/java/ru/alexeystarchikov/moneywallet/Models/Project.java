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
public class Project {

    @PrimaryKey
    @ColumnInfo(name = "ProjectID")
    private int mId;
    @ColumnInfo(name = "Name")
    private String mName;
    @ColumnInfo(name = "FullName")
    private String mFullName;
    @ColumnInfo(name = "Description")
    @Nullable
    private String mDescription;
    @ForeignKey(
            entity = Project.class,
            parentColumns = "ProjectID",
            childColumns = "ParentProjectProjectID"
    )
    @ColumnInfo(name = "ParentProjectProjectID")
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
}
