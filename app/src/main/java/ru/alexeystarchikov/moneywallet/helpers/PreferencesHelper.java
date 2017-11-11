package ru.alexeystarchikov.moneywallet.helpers;

import android.content.Context;
import android.preference.PreferenceManager;

import ru.alexeystarchikov.moneywallet.R;

/**
 * Created by alexe on 21.10.2017.
 */

public final class PreferencesHelper {

    public static void fillDefaultValues(Context context) {
        PreferenceManager.setDefaultValues(context, R.xml.preferences_application, false);
        PreferenceManager.setDefaultValues(context, R.xml.preferences_transactions, false);
        PreferenceManager.setDefaultValues(context, R.xml.preferences_database, false);
        PreferenceManager.setDefaultValues(context, R.xml.preferences_synchronization, false);
    }

}
