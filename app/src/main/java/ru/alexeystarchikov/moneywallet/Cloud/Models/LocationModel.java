package ru.alexeystarchikov.moneywallet.Cloud.Models;

import android.app.Activity;
import android.os.Parcel;
import android.os.Parcelable;
import android.text.TextUtils;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.LocationSourceEnum;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;

public class LocationModel implements Parcelable {
    public String ID;
    public String Latitude;
    public String Longitude;
    public String Accuracy;
    public String Altitude;
    public String AltitudeAccuracy;
    public String Source;

    public static LocationModel toLocationModel(int transactionId, Activity activity) {
        MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(activity.getApplicationContext());
        TransactionLocation location = db.getTransactionDao().getLocation(transactionId);
        if (location == null)
            return null;
        LocationModel model = new LocationModel();
        model.ID = Integer.toString(location.getId());
        model.Latitude = Double.toString(location.getLatitude());
        model.Longitude = Double.toString(location.getLongitude());
        model.Accuracy = Double.toString(location.getAccuracy());
        if (location.getAltitude() != null) {
            model.Altitude = Double.toString(location.getAltitude());
        }
        model.AltitudeAccuracy = Double.toString(location.getAltitudeAccuracy());
        model.Source = location.getLocationSource().toString();
        return model;
    }

    public static TransactionLocation toTransactionLocation(LocationModel model) {
        TransactionLocation location = new TransactionLocation();
        location.setLatitude(Double.parseDouble(model.Latitude));
        location.setLongitude(Double.parseDouble(model.Longitude));
        location.setAccuracy(Double.parseDouble(model.Accuracy));
        if (!TextUtils.isEmpty(model.Altitude)) {
            location.setAltitude(Double.parseDouble(model.Altitude));
        }
        location.setAltitudeAccuracy(Double.parseDouble(model.AltitudeAccuracy));
        location.setLocationSource(LocationSourceEnum.parse(model.Source));
        return location;
    }

    public LocationModel() {

    }

    protected LocationModel(Parcel in) {
        ID = in.readString();
        Latitude = in.readString();
        Longitude = in.readString();
        Accuracy = in.readString();
        if (in.readByte() == 0) {
            Altitude = null;
        } else {
            Altitude = in.readString();
        }
        AltitudeAccuracy = in.readString();
        Source = in.readString();
    }

    public static final Creator<LocationModel> CREATOR = new Creator<LocationModel>() {
        @Override
        public LocationModel createFromParcel(Parcel in) {
            return new LocationModel(in);
        }

        @Override
        public LocationModel[] newArray(int size) {
            return new LocationModel[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int flags) {
        parcel.writeString(ID);
        parcel.writeString(Latitude);
        parcel.writeString(Longitude);
        parcel.writeString(Accuracy);
        if (Altitude != null && Altitude.length() > 0) {
            parcel.writeByte((byte)1);
            parcel.writeString(Altitude);
        } else {
            parcel.writeByte((byte)0);
        }
        parcel.writeString(AltitudeAccuracy);
        parcel.writeString(Source);
    }
}
