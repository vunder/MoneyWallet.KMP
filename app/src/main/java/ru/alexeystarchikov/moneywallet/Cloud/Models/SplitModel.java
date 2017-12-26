package ru.alexeystarchikov.moneywallet.Cloud.Models;

import android.app.Activity;
import android.os.Parcel;
import android.os.Parcelable;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Split;

public class SplitModel implements Parcelable {
    public String ID;
    public String Amount;
    public String Category;
    public String Project;
    public String Memo;

    public static SplitModel toSplitModel(int splitId, Activity activity) {
        MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(activity.getApplicationContext());
        return toSplitModel(db.getTransactionDao().getSplit(splitId), activity);
    }

    public static SplitModel toSplitModel(Split split, Activity activity) {
        if (split == null)
            return null;
        MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(activity.getApplicationContext());
        SplitModel model = new SplitModel();
        model.ID = Integer.toString(split.getId());
        model.Amount = split.getAmount().toString();
        if (split.getCategoryId() != null) {
            model.Category = db.getCategoryDao().get(split.getCategoryId()).getFullName();
        }
        if (split.getProjectId() != null) {
            model.Project = db.getProjectDao().get(split.getProjectId()).getFullName();
        }
        if (split.getMemo() != null && split.getMemo().trim().length() > 0) {
            model.Memo = split.getMemo();
        }
        return model;
    }

    public SplitModel() {

    }

    protected SplitModel(Parcel in) {
        ID = in.readString();
        Amount = in.readString();
        if (in.readByte() == 0) {
            Category = null;
        } else {
            Category = in.readString();
        }
        if (in.readByte() == 0) {
            Project = null;
        } else {
            Project = in.readString();
        }
        if (in.readByte() == 0) {
            Memo = null;
        } else {
            Memo = in.readString();
        }
    }

    public static final Creator<SplitModel> CREATOR = new Creator<SplitModel>() {
        @Override
        public SplitModel createFromParcel(Parcel in) {
            return new SplitModel(in);
        }

        @Override
        public SplitModel[] newArray(int size) {
            return new SplitModel[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int flags) {
        parcel.writeString(ID);
        parcel.writeString(Amount);
        if (Category != null && Category.length() > 0) {
            parcel.writeByte((byte)1);
            parcel.writeString(Category);
        } else {
            parcel.writeByte((byte)0);
        }
        if (Project != null && Project.length() > 0) {
            parcel.writeByte((byte)1);
            parcel.writeString(Project);
        } else {
            parcel.writeByte((byte)0);
        }
        if (Memo != null && Memo.length() > 0) {
            parcel.writeByte((byte)1);
            parcel.writeString(Memo);
        } else {
            parcel.writeByte((byte)0);
        }
    }
}
