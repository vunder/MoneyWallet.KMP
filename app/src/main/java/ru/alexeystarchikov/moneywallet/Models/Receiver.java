package ru.alexeystarchikov.moneywallet.Models;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

import java.util.Objects;

@Entity(tableName = "Receiver")
public class Receiver implements Parcelable {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "ReceiverID")
    private int mId;

    @ColumnInfo(name = "Name")
    @NonNull
    private String mName;

    //    @ColumnInfo(name = "FullName")
//    private String mFullName;

    @ColumnInfo(name = "Description")
    private String mDescription;

    public Receiver() {

    }

    @Ignore
    public Receiver (@NonNull String name) {
        mName = name;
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

    private Receiver(Parcel in) {
        mId = in.readInt();
        mName = Objects.requireNonNull(in.readString());
        mDescription = in.readString();
    }

    public static final Creator<Receiver> CREATOR = new Creator<Receiver>() {
        @Override
        public Receiver createFromParcel(Parcel in) {
            return new Receiver(in);
        }

        @Override
        public Receiver[] newArray(int size) {
            return new Receiver[size];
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
        parcel.writeString(mDescription);
    }
}
