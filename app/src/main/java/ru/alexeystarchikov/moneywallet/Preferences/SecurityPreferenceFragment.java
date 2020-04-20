package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreference;

import ru.alexeystarchikov.moneywallet.Dialogs.PINDialogFragment;
import ru.alexeystarchikov.moneywallet.Encryption;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class SecurityPreferenceFragment extends PreferenceFragmentCompat implements SharedPreferences.OnSharedPreferenceChangeListener {
    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.preferences_security, rootKey);
        getPreferenceManager().getSharedPreferences().registerOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onDestroy() {
        getPreferenceManager().getSharedPreferences().unregisterOnSharedPreferenceChangeListener(this);
        super.onDestroy();
    }

    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        if (preference.getKey().equals("change_password") && getActivity() != null) {
            SharedPreferences sharedPreferences = getPreferenceManager().getSharedPreferences();
            String pin = Encryption.decrypt(sharedPreferences.getString(PreferencesHelper.PASSWORD_PIN_VALUE, ""));
            PINDialogFragment.changePin(pin, getActivity().getSupportFragmentManager())
                    .onErrorReturnItem("")
                    .filter(x -> !StringUtils.isEmpty(x))
                    .doOnSuccess(x -> sharedPreferences.edit().putString(PreferencesHelper.PASSWORD_PIN_VALUE, Encryption.encrypt(x)).apply())
                    .subscribe();
            return true;
        }
        return super.onPreferenceTreeClick(preference);
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (getActivity() == null)
            return;

        if (key.equals(PreferencesHelper.PASSWORD_PROTECTION)) {
            boolean protection = sharedPreferences.getBoolean(PreferencesHelper.PASSWORD_PROTECTION, false);
            if (protection) {
                if (!sharedPreferences.contains(PreferencesHelper.PASSWORD_PIN_VALUE)) {
                    PINDialogFragment.newPin(true, getActivity().getSupportFragmentManager())
                            .doOnError(x -> {
                                SwitchPreference sp = this.findPreference(PreferencesHelper.PASSWORD_PROTECTION);
                                if (sp != null)
                                    sp.setChecked(false);
                            })
                            .onErrorReturnItem("")
                            .filter(x -> !StringUtils.isEmpty(x))
                            .doOnSuccess(x -> sharedPreferences.edit().putString(PreferencesHelper.PASSWORD_PIN_VALUE, Encryption.encrypt(x)).apply())
                            .subscribe();
                }
            } else {
                if (sharedPreferences.contains(PreferencesHelper.PASSWORD_PIN_VALUE)) {
                    String pin = Encryption.decrypt(sharedPreferences.getString(PreferencesHelper.PASSWORD_PIN_VALUE, ""));
                    PINDialogFragment.askPin(
                            pin,
                            true,
                            sharedPreferences.getBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, false),
                            getActivity().getSupportFragmentManager()
                    )
                            .doOnSuccess(x -> {
                                if (x) {
                                    sharedPreferences.edit().remove(PreferencesHelper.PASSWORD_PIN_VALUE).apply();
                                } else {
                                    SwitchPreference sp = this.findPreference(PreferencesHelper.PASSWORD_PROTECTION);
                                    if (sp != null)
                                        sp.setChecked(true);
                                }
                            })
                            .subscribe();
                }
            }
        }
    }
}
