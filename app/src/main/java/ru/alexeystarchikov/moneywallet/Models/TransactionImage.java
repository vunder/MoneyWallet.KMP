package ru.alexeystarchikov.moneywallet.Models;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "TransactionImage",
        indices = {@Index(name = "TransactionImageTransactionIndex", value = "ParentTransactionTransactionID")}
)
public class TransactionImage implements Parcelable {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "TransactionImageID")
    private int mId;

    @ColumnInfo(name = "ParentTransactionTransactionID")
    private int mTransactionId;

    @ColumnInfo(name = "Image")
    private byte[] mImage;

//    @ColumnInfo(name = "Note")
//    private String mNote;
    @ColumnInfo(name = "Note")
    private Integer mNote;

    public TransactionImage() {
    }

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

    public int getTransactionId() {
        return mTransactionId;
    }

    public void setTransactionId(int transactionId) {
        mTransactionId = transactionId;
    }

    public byte[] getImage() {
        return mImage;
    }

    public void setImage(byte[] image) {
        mImage = image;
    }

//    public String getNote() {
//        return mNote;
//    }
//
//    public void setNote(String note) {
//        mNote = note;
//    }

    public Integer getNote() {
        return mNote;
    }

    public void setNote(Integer note) {
        mNote = note;
    }

    private TransactionImage(Parcel in) {
        mId = in.readInt();
        mTransactionId = in.readInt();
        in.readByteArray(mImage);
//        mNote = in.readString();
        if (in.readByte() == 0) {
            mNote = null;
        } else {
            mNote = in.readInt();
        }
    }

    public static final Creator<TransactionImage> CREATOR = new Creator<TransactionImage>() {
        @Override
        public TransactionImage createFromParcel(Parcel in) {
            return new TransactionImage(in);
        }

        @Override
        public TransactionImage[] newArray(int size) {
            return new TransactionImage[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int flags) {
        parcel.writeInt(mId);
        parcel.writeInt(mTransactionId);
        parcel.writeByteArray(mImage);
//        parcel.writeString(mNote);
        if (mNote == null) {
            parcel.writeByte((byte) 0);
        } else {
            parcel.writeByte((byte) 1);
            parcel.writeInt(mNote);
        }
    }
}
