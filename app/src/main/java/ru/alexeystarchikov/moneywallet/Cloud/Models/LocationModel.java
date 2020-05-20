package ru.alexeystarchikov.moneywallet.Cloud.Models;

import android.os.Parcel;
import android.os.Parcelable;

import java.text.NumberFormat;
import java.text.ParseException;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Models.LocationSourceEnum;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;
import ru.alexeystarchikov.moneywallet.StringUtils;

public class LocationModel implements Parcelable {
    private static Locale EN_US_LOCALE = new Locale("en", "US");
    private static NumberFormat EN_US_FORMAT = NumberFormat.getInstance(EN_US_LOCALE);

    public String ID;
    public String Latitude;
    public String Longitude;
    public String Accuracy;
    public String Altitude;
    public String AltitudeAccuracy;
    public String Source;

    static LocationModel toLocationModel(TransactionLocation location) {
        if (location == null)
            return null;
        LocationModel model = new LocationModel();
        model.ID = Integer.toString(location.getId());
        model.Latitude = String.format(EN_US_LOCALE, "%f", location.getLatitude());
        model.Longitude = String.format(EN_US_LOCALE, "%f", location.getLongitude());
        model.Accuracy = String.format(EN_US_LOCALE, "%f", location.getAccuracy());
        if (location.getAltitude() != null) {
            model.Altitude = String.format(EN_US_LOCALE, "%f", location.getAltitude());
        }
        if (location.getAltitudeAccuracy() != null) {
            model.AltitudeAccuracy = String.format(EN_US_LOCALE, "%f", location.getAltitudeAccuracy());
        }
        model.Source = location.getLocationSource().toString();
        return model;
    }

    public static TransactionLocation toTransactionLocation(LocationModel model) {
        TransactionLocation location = new TransactionLocation();
        location.setLatitude(parseDouble(model.Latitude));
        location.setLongitude(parseDouble(model.Longitude));
        location.setAccuracy(parseDouble(model.Accuracy));
        if (!StringUtils.isEmpty(model.Altitude)) {
            location.setAltitude(parseDouble(model.Altitude));
        }
        location.setAltitudeAccuracy(parseDouble(model.AltitudeAccuracy));
        location.setLocationSource(LocationSourceEnum.parse(model.Source));
        return location;
    }

    public LocationModel() {

    }

    private LocationModel(Parcel in) {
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

    private static double parseDouble(String value) {
        try {
            Number number = EN_US_FORMAT.parse(value);
            if (number != null)
                return number.doubleValue();
        } catch (ParseException ignored) {
        }
        return Double.parseDouble(value);
    }
}
