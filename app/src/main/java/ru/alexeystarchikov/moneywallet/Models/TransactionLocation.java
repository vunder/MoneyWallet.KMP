package ru.alexeystarchikov.moneywallet.Models;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;
import androidx.annotation.Nullable;

@Entity(tableName = "TransactionLocation")
@TypeConverters({ LocationSourceEnumTypeConverter.class })
public class TransactionLocation implements Parcelable {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "TransactionLocationID")
    private int mId;

    @ColumnInfo(name = "ParentTransactionTransactionID")
    private int mTransactionId;

    @ColumnInfo(name = "Latitude")
    private double mLatitude;

    @ColumnInfo(name = "Longitude")
    private double mLongitude;

    @ColumnInfo(name = "Altitude")
    @Nullable
    private Double mAltitude;

    @ColumnInfo(name = "Accuracy")
    private double mAccuracy;

    @ColumnInfo(name = "AltitudeAccuracy")
    private Double mAltitudeAccuracy;

    @ColumnInfo(name = "Source", defaultValue = "0")
    private LocationSourceEnum mLocationSource;

    public TransactionLocation() {}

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

    public double getLatitude() {
        return mLatitude;
    }

    public void setLatitude(double latitude) {
        mLatitude = latitude;
    }

    public double getLongitude() {
        return mLongitude;
    }

    public void setLongitude(double longitude) {
        mLongitude = longitude;
    }

    @Nullable
    public Double getAltitude() {
        return mAltitude;
    }

    public void setAltitude(@Nullable Double altitude) {
        mAltitude = altitude;
    }

    public double getAccuracy() {
        return mAccuracy;
    }

    public void setAccuracy(double accuracy) {
        mAccuracy = accuracy;
    }

    public Double getAltitudeAccuracy() {
        return mAltitudeAccuracy;
    }

    public void setAltitudeAccuracy(Double altitudeAccuracy) {
        mAltitudeAccuracy = altitudeAccuracy;
    }

    public LocationSourceEnum getLocationSource() {
        return mLocationSource;
    }

    public void setLocationSource(LocationSourceEnum locationSource) {
        mLocationSource = locationSource;
    }

    public void assignData(TransactionLocation source) {
        mLatitude = source.mLatitude;
        mLongitude = source.mLongitude;
        mAltitude = source.mAltitude;
        mAccuracy = source.mAccuracy;
        mAltitudeAccuracy = source.mAltitudeAccuracy;
        mLocationSource = source.mLocationSource;
    }

    private TransactionLocation(Parcel in) {
        mId = in.readInt();
        mTransactionId = in.readInt();
        mLatitude = in.readDouble();
        mLongitude = in.readDouble();
        mAltitude = (Double) in.readSerializable();
        mAccuracy = in.readDouble();
        mAltitudeAccuracy = in.readDouble();
        mLocationSource = LocationSourceEnumTypeConverter.toEnum(in.readInt());
    }

    public static final Creator<TransactionLocation> CREATOR = new Creator<TransactionLocation>() {
        @Override
        public TransactionLocation createFromParcel(Parcel in) {
            return new TransactionLocation(in);
        }

        @Override
        public TransactionLocation[] newArray(int size) {
            return new TransactionLocation[size];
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
        parcel.writeDouble(mLatitude);
        parcel.writeDouble(mLongitude);
        parcel.writeSerializable(mAltitude);
        parcel.writeDouble(mAccuracy);
        parcel.writeDouble(mAltitudeAccuracy);
        parcel.writeInt(LocationSourceEnumTypeConverter.toInt(mLocationSource));
    }
}
