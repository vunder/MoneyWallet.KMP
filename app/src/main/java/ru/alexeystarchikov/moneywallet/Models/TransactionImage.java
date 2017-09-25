package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.ForeignKey;
import android.arch.persistence.room.PrimaryKey;

/**
 * Created by alexe on 27.08.2017.
 */

//@Entity(tableName = "TransactionImage")
public class TransactionImage {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "TransactionImageID")
    private int mId;
    @ColumnInfo(name = "ParentTransactionTransactionID")
    private int mTransactionId;
    @ColumnInfo(name = "Image")
    private byte[] mImage;
    @ColumnInfo(name = "Note")
    private String mNote;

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

    public String getNote() {
        return mNote;
    }

    public void setNote(String note) {
        mNote = note;
    }

}
