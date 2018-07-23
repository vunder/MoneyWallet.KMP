package ru.alexeystarchikov.moneywallet.Reports.Models;

import android.os.Parcel;
import android.os.Parcelable;

public class ReportSettingsInfo implements Parcelable {

    public String ReportType;
    public String ConfigName;
    public ReportSettings[] Settings;

    private ReportSettingsInfo(Parcel in) {
        ReportType = in.readString();
        ConfigName = in.readString();
        Settings = new ReportSettings[in.readInt()];
        for (int i = 0; i < Settings.length; ++i) {
            Settings[i] = ReportSettings.fromInt(in.readInt());
        }
    }

    public static final Creator<ReportSettingsInfo> CREATOR = new Creator<ReportSettingsInfo>() {
        @Override
        public ReportSettingsInfo createFromParcel(Parcel in) {
            return new ReportSettingsInfo(in);
        }

        @Override
        public ReportSettingsInfo[] newArray(int size) {
            return new ReportSettingsInfo[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int flags) {
        parcel.writeString(ReportType);
        parcel.writeString(ConfigName);
        parcel.writeInt(Settings.length);
        for (ReportSettings setting : Settings) {
            parcel.writeInt(setting.getInt());
        }
    }

}
