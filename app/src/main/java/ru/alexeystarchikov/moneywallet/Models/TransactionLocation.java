package ru.alexeystarchikov.moneywallet.Models;

/**
 * Created by alexe on 27.08.2017.
 */

public class TransactionLocation {
    private int mId;
    private int mTransactionId;
    private double mLatitude;
    private double mLongitude;
    private Double mAltitude;
    private double mAccuracy;
    private double mAltitudeAccuracy;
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

    public void setAltitude(Double altitude) {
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
}
