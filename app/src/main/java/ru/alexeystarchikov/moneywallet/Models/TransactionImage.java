package ru.alexeystarchikov.moneywallet.Models;

/**
 * Created by alexe on 27.08.2017.
 */

public class TransactionImage {
    private int mId;
    private int mTransactionId;
    private byte[] mImage;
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
