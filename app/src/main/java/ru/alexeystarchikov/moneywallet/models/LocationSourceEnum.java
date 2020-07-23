package ru.alexeystarchikov.moneywallet.models;

import androidx.annotation.NonNull;

public enum LocationSourceEnum {
    None,
    Cellular,
    Satellite,
    WiFi,
    IPAddress,
    Unknown,
    Manual;

    @NonNull
    @Override
    public String toString() {
        switch (this) {
            case None:
                return "None";
            case Cellular:
                return "Cellular";
            case Satellite:
                return "Satellite";
            case WiFi:
                return "WiFi";
            case IPAddress:
                return "IPAddress";
            case Unknown:
                return "Unknown";
            case Manual:
                return "Manual";
        }
        return null;
    }

    public static LocationSourceEnum parse(String s) {
        switch (s) {
            case "None":
                return None;
            case "Cellular":
                return Cellular;
            case "Satellite":
                return Satellite;
            case "WiFi":
                return WiFi;
            case "IPAddress":
                return IPAddress;
            case "Unknown":
                return Unknown;
            case "Manual":
                return Manual;
        }
        return Unknown;
    }

}
