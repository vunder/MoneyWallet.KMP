package ru.alexeystarchikov.moneywallet.Services.Notifications.Models;

import android.os.Parcel;
import android.os.Parcelable;

import java.math.BigDecimal;

import ru.alexeystarchikov.moneywallet.models.Category;
import ru.alexeystarchikov.moneywallet.models.Project;

public class SplitNotificationModel implements Parcelable {

    public int Id;
    public BigDecimal Amount;
    public Project Project = null;
    public Category Category = null;
    public String Memo;

    public SplitNotificationModel() {}

    private SplitNotificationModel(Parcel in) {
        Id = in.readInt();
        Amount = (BigDecimal) in.readSerializable();
        if (in.readByte() == 1) {
            Project = ru.alexeystarchikov.moneywallet.models.Project.CREATOR.createFromParcel(in);
        }
        if (in.readByte() == 1) {
            Category = ru.alexeystarchikov.moneywallet.models.Category.CREATOR.createFromParcel(in);
        }
        Memo = in.readString();
    }

    public static final Creator<SplitNotificationModel> CREATOR = new Creator<SplitNotificationModel>() {
        @Override
        public SplitNotificationModel createFromParcel(Parcel in) {
            return new SplitNotificationModel(in);
        }

        @Override
        public SplitNotificationModel[] newArray(int size) {
            return new SplitNotificationModel[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int flags) {
        parcel.writeInt(Id);
        parcel.writeSerializable(Amount);
        parcel.writeByte(Project != null ? (byte)1 : 0);
        if (Project != null) {
            parcel.writeParcelable(Project, flags);
        }
        parcel.writeByte(Category != null ? (byte)1 : 0);
        if (Category != null) {
            parcel.writeParcelable(Category, flags);
        }
        parcel.writeString(Memo);
    }
}
