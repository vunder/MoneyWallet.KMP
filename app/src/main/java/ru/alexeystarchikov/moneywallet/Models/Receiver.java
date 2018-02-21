package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.Ignore;
import android.arch.persistence.room.PrimaryKey;

@Entity(tableName = "Receiver")
public class Receiver {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "ReceiverID")
    private int mId;
    @ColumnInfo(name = "Name")
    private String mName;
//    @ColumnInfo(name = "FullName")
//    private String mFullName;
    @ColumnInfo(name = "Description")
    private String mDescription;

    public Receiver() {

    }

    @Ignore
    public Receiver (String name) {
        mName = name;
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

//    public String getFullName() {
//        return mFullName;
//    }

//    public void setFullName(String fullName) {
//        mFullName = fullName;
//    }

    public String getDescription() {
        return mDescription;
    }

    public void setDescription(String description) {
        mDescription = description;
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == null)
            return false;

        if (super.equals(obj))
            return true;

        Receiver other = (Receiver) obj;
        return mId == other.mId;
    }

}
