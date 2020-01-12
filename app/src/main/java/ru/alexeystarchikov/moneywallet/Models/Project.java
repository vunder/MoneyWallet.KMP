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

@Entity(tableName = "Project",
        indices = {@Index(name = "ProjectIndex", value = "ParentProjectProjectID")}
)
public class Project implements Parcelable {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "ProjectID")
    private int mId;

    @ColumnInfo(name = "Name")
    @NonNull
    private String mName;

    @ColumnInfo(name = "FullName")
    private String mFullName;

    @ColumnInfo(name = "Description")
    @Nullable
    private String mDescription;

    @ColumnInfo(name = "ParentProjectProjectID")
    @Nullable
    private Integer mParentId;

    public Project() {
    }

    @Ignore
    public Project(String name) {
        this(name, null);
    }

    @Ignore
    public Project(@NonNull String name, @Nullable Project parent) {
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

    private Project(Parcel in) {
        mId = in.readInt();
        mName = in.readString();
        mFullName = in.readString();
        mDescription = in.readString();
        mParentId = (Integer) in.readSerializable();
    }

    public static final Creator<Project> CREATOR = new Creator<Project>() {
        @Override
        public Project createFromParcel(Parcel in) {
            return new Project(in);
        }

        @Override
        public Project[] newArray(int size) {
            return new Project[size];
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
        parcel.writeSerializable(mParentId);
    }
}
