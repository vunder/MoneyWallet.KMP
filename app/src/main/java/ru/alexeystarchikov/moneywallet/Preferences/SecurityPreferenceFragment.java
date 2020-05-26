package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.biometric.BiometricManager;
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
        if (getContext() != null) {
            BiometricManager biometricManager = BiometricManager.from(getContext());
            SwitchPreference sp = findPreference(PreferencesHelper.BIOMETRICS_PROTECTION);
            if (sp != null) {
                switch (biometricManager.canAuthenticate()) {
                    case BiometricManager.BIOMETRIC_SUCCESS:
                        sp.setVisible(true);
                        sp.setSummary(R.string.prefs_security_biometrics_description);
                        break;
                    case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                    case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                        sp.setVisible(false);
                        sp.setChecked(false);
                        break;
                    case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                        sp.setVisible(true);
                        sp.setDependency(null);
                        sp.setEnabled(false);
                        sp.setChecked(false);
                        sp.setSummary(R.string.prefs_security_biometrics_no_associations);
                        break;
                }
            }
        }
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
                SwitchPreference preference = findPreference(PreferencesHelper.BIOMETRICS_PROTECTION);
                if (preference != null)
                    preference.setChecked(false);
                sharedPreferences.edit().putBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, false).apply();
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
                                    sharedPreferences.edit()
                                            .remove(PreferencesHelper.PASSWORD_PIN_VALUE)
                                            .putBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, false)
                                            .apply();
                                    SwitchPreference preference = findPreference(PreferencesHelper.BIOMETRICS_PROTECTION);
                                    if (preference != null)
                                        preference.setChecked(false);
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
