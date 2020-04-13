package ru.alexeystarchikov.moneywallet.Services.Notifications.Models;

import android.os.Parcel;
import android.os.Parcelable;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.TransactionImage;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;

public class TransactionNotificationModel implements Parcelable {

    public int Id;
    public Receiver Receiver;
    public Date Date;
    public Account Account;
    public BigDecimal Amount;
    public Category Category = null;
    public Project Project = null;
    public boolean Confirmed;
    public String Number;
    public String Memo;
    public String Contact;

    public TransactionLocation Location;
    public List<SplitNotificationModel> Splits;
    public List<TransactionImage> Images;
    public List<String> Tags;

    public TransactionNotificationModel() {}

    private TransactionNotificationModel(Parcel in) {
        Id = in.readInt();
        if (in.readByte() == 1) {
            Receiver = ru.alexeystarchikov.moneywallet.Models.Receiver.CREATOR.createFromParcel(in);
        }
        Date = (Date)in.readSerializable();
        Account = ru.alexeystarchikov.moneywallet.Models.Account.CREATOR.createFromParcel(in);
        Amount = (BigDecimal) in.readSerializable();
        if (in.readByte() == 1) {
            Category = ru.alexeystarchikov.moneywallet.Models.Category.CREATOR.createFromParcel(in);
        }
        if (in.readByte() == 1) {
            Project = ru.alexeystarchikov.moneywallet.Models.Project.CREATOR.createFromParcel(in);
        }
        Confirmed = in.readByte() == 1;
        Number = in.readString();
        Memo = in.readString();
        Contact = in.readString();
        if (in.readByte() == 1) {
            Location = ru.alexeystarchikov.moneywallet.Models.TransactionLocation.CREATOR.createFromParcel(in);
        }
        in.readTypedList(Splits, SplitNotificationModel.CREATOR);
        in.readTypedList(Images, TransactionImage.CREATOR);
        in.readStringList(Tags);
    }

    public static final Creator<TransactionNotificationModel> CREATOR = new Creator<TransactionNotificationModel>() {
        @Override
        public TransactionNotificationModel createFromParcel(Parcel in) {
            return new TransactionNotificationModel(in);
        }

        @Override
        public TransactionNotificationModel[] newArray(int size) {
            return new TransactionNotificationModel[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int flags) {
        parcel.writeInt(Id);
        parcel.writeByte(Receiver != null ? (byte)1 : 0);
        if (Receiver != null) {
            parcel.writeParcelable(Receiver, flags);
        }
        parcel.writeSerializable(Date);
        parcel.writeParcelable(Account, flags);
        parcel.writeSerializable(Amount);
        parcel.writeByte(Category != null ? (byte)1 : 0);
        if (Category != null) {
            parcel.writeParcelable(Category, flags);
        }
        parcel.writeByte(Project != null ? (byte)1 : 0);
        if (Project != null) {
            parcel.writeParcelable(Project, flags);
        }
        parcel.writeByte(Confirmed ? (byte)1 : 0);
        parcel.writeString(Number);
        parcel.writeString(Memo);
        parcel.writeString(Contact);
        parcel.writeByte(Location != null ? (byte)1 : 0);
        if (Location != null) {
            parcel.writeParcelable(Location, flags);
        }
        parcel.writeTypedList(Splits);
        parcel.writeTypedList(Images);
        parcel.writeStringList(Tags);
    }
}
