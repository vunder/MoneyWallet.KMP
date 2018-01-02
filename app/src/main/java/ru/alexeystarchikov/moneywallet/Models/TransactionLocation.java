package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.PrimaryKey;
import android.arch.persistence.room.TypeConverters;
import android.support.annotation.Nullable;

/**
 * Created by alexe on 27.08.2017.
 */

@Entity(tableName = "TransactionLocation")
@TypeConverters({ LocationSourceEnumTypeConverter.class })
public class TransactionLocation {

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
    private double mAltitudeAccuracy;
    @ColumnInfo(name = "Source")
    private LocationSourceEnum mLocationSource;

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

    public double getAltitudeAccuracy() {
        return mAltitudeAccuracy;
    }

    public void setAltitudeAccuracy(double altitudeAccuracy) {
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

}
