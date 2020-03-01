package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;

import ru.alexeystarchikov.moneywallet.AppAboutActivity;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class SettingsFragment extends PreferenceFragmentCompat {
    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.app_preferences, rootKey);
//        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
        //Do not add "purchase" is case there is no info in options
        //It means that purchase history processing failed in the main activity
//        if (preferences.contains(PreferencesHelper.PRO_VERSION_AVAILABILITY) &&
//                !preferences.getBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, false) &&
//                BillingProcessor.isIabServiceAvailable(this)) {
//            Header header = new Header();
//            header.titleRes = R.string.prefs_purchase;
//            header.summaryRes = R.string.prefs_purchase_description;
//            header.iconRes = R.drawable.ic_shopping_cart_black_24dp;
//            target.add(target.size() - 2, header);
//        }
    }

    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        if (preference.getTitle() == getString(R.string.prefs_about)) {
            startActivity(AppAboutActivity.newIntent(getContext()));
        }
        return super.onPreferenceTreeClick(preference);
    }
}
