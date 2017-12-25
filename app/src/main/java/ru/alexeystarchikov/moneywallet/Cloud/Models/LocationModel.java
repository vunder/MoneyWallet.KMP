package ru.alexeystarchikov.moneywallet.Cloud.Models;

import android.app.Activity;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;

public class LocationModel {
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
}
