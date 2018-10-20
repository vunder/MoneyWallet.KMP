package ru.alexeystarchikov.moneywallet.Services.Notifications.Models;

import android.os.Parcel;
import android.os.Parcelable;

public class TransactionNotification implements Parcelable {

    public TransactionNotificationModel Transaction;
    public TransactionNotificationModel OtherTransaction;
    public boolean FromSync;

    public TransactionNotification() {}

    private TransactionNotification(Parcel in) {
        Transaction = TransactionNotificationModel.CREATOR.createFromParcel(in);
        if (in.readByte() == 1) {
            OtherTransaction = TransactionNotificationModel.CREATOR.createFromParcel(in);
        }
        FromSync = in.readByte() == 1;
    }

    public static final Creator<TransactionNotification> CREATOR = new Creator<TransactionNotification>() {
        @Override
        public TransactionNotification createFromParcel(Parcel in) {
            return new TransactionNotification(in);
        }

        @Override
        public TransactionNotification[] newArray(int size) {
            return new TransactionNotification[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int flags) {
        parcel.writeParcelable(Transaction, flags);
        parcel.writeByte(OtherTransaction != null ? (byte)1 : 0);
        if (OtherTransaction != null) {
            parcel.writeParcelable(OtherTransaction, flags);
        }
        parcel.writeByte(FromSync ? (byte)1 : 0);
    }
}
