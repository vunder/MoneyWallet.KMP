package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.preference.EditTextPreference;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.preference.PreferenceScreen;
import android.preference.SwitchPreference;
import android.support.annotation.Nullable;
import android.widget.Toast;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

import ru.alexeystarchikov.moneywallet.AppCompatPreferenceActivity;
import ru.alexeystarchikov.moneywallet.BuildConfig;
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Encryption;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class SettingsActivity extends AppCompatPreferenceActivity {

    @Override
    public void onBuildHeaders(List<Header> target) {
        loadHeadersFromResource(R.xml.preferences_headers, target);

        target.get(target.size() - 1).summary = BuildConfig.VERSION_NAME;
    }

    @Override
    protected boolean isValidFragment(String fragmentName) {
        return PreferenceFragment.class.getName().equals(fragmentName)
                || ApplicationPreferenceFragment.class.getName().equals(fragmentName)
                || TransactionsPreferenceFragment.class.getName().equals(fragmentName)
                || DatabasePreferenceFragment.class.getName().equals(fragmentName)
                || SynchronizationPreferenceFragment.class.getName().equals(fragmentName);
    }

    public static class ApplicationPreferenceFragment extends PreferenceFragment {

        @Override
        public void onCreate(@Nullable Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);

            addPreferencesFromResource(R.xml.preferences_application);
        }
    }

    public static class TransactionsPreferenceFragment extends PreferenceFragment {

        @Override
        public void onCreate(@Nullable Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);

            addPreferencesFromResource(R.xml.preferences_transactions);
        }
    }

    public static class DatabasePreferenceFragment extends PreferenceFragment {

        @Override
        public void onCreate(@Nullable Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);

            addPreferencesFromResource(R.xml.preferences_database);
        }

        private static final int FILE_SELECT_CODE = 10;

        @Override
        public boolean onPreferenceTreeClick(PreferenceScreen preferenceScreen, Preference preference) {
            if (preference.getKey() != null && preference.getKey().equals("button_database_restore")) {
                    Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                    intent.setType("*/*");
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    try {
                        startActivityForResult(
                                Intent.createChooser(intent, getString(R.string.title_settings_restore_choose_file)),
                                FILE_SELECT_CODE);
                    } catch (android.content.ActivityNotFoundException ex) {
                        // Potentially direct the user to the Market with a Dialog
                        Toast.makeText(getActivity(),
                                R.string.title_settings_restore_install_file_manager,
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                    return true;
            }
            return false;
        }

        @Override
        public void onActivityResult(int requestCode, int resultCode, Intent data) {
            switch (requestCode) {
                case FILE_SELECT_CODE:
                    if (resultCode == RESULT_OK) {
                        // Get the Uri of the selected file
                        Uri uri = data.getData();
                        InputStream is = null;
                        OutputStream os = null;
                        try {
                            is = getActivity().getContentResolver().openInputStream(uri);
                            os = new FileOutputStream(getActivity().getDatabasePath("moneywallet.sqlite"));
                            Encryption.decrypt(is, os);
                            PreferencesHelper.restoreValues(getActivity(),
                                    MoneyWalletDatabase.getInstance(getActivity().getApplicationContext())
                                            .getOptionDao()
                                            .getAll()
                            );
                        } catch (Exception e) {
                            e.printStackTrace();
                        } finally {
                            try {
                                is.close();
                            } catch (IOException e) {
                                e.printStackTrace();
                            }
                            try {
                                os.close();
                            } catch (IOException e) {
                                e.printStackTrace();
                            }
                        }
                    }
                    break;
            }
            super.onActivityResult(requestCode, resultCode, data);
        }

    }

    public static class SynchronizationPreferenceFragment extends PreferenceFragment
            implements SharedPreferences.OnSharedPreferenceChangeListener {

        private OneDriveClientWrapper mOneDriveClientWrapper;

        private OneDriveClientWrapper getOneDriveClientWrapper() {
            if (mOneDriveClientWrapper == null) {
                mOneDriveClientWrapper = OneDriveClientWrapper.getInstance(getActivity());
            }
            return mOneDriveClientWrapper;
        }

        @Override
        public void onCreate(@Nullable Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);

            addPreferencesFromResource(R.xml.preferences_synchronization);

            EditTextPreference etp = (EditTextPreference)findPreference("sync_device_name");
//            if (etp.getText() == null) {
//                etp.setText(Settings.Secure.getString(getActivity().getContentResolver(),
//                        Settings.Secure.ANDROID_ID));
//            }
            etp.setSummary(etp.getText());

            SyncSubscribersPreference ssp =
                    (SyncSubscribersPreference)findPreference("sync_subscribers");
            ssp.setSummary(ssp.getValue());
            ssp.setDeviceName(etp.getText());
        }

        @Override
        public void onResume() {
            super.onResume();

            SharedPreferences sharedPreferences = getPreferenceScreen().getSharedPreferences();
            sharedPreferences.registerOnSharedPreferenceChangeListener(this);

            updateAvailability();
        }

        @Override
        public void onPause() {
            super.onPause();
            getPreferenceScreen().getSharedPreferences()
                    .unregisterOnSharedPreferenceChangeListener(this);
        }

        @Override
        public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
            final String deviceName = sharedPreferences.getString("sync_device_name", "");
            SyncSubscribersPreference ssp =
                    (SyncSubscribersPreference)findPreference("sync_subscribers");
            switch (key) {
                case "sync_enabled":
                    findPreference(key).setEnabled(false);
                    if (sharedPreferences.getBoolean(key, false)) {
                        Toast.makeText(
                                getActivity(),
                                String.format("Registering device \"%s\"...", deviceName),
                                Toast.LENGTH_SHORT
                        ).show();
                        getOneDriveClientWrapper()
                                .register(deviceName, (success) -> {
                                    findPreference(key).setEnabled(true);
                                    Toast.makeText(
                                            getActivity(),
                                            success
                                                ? String.format("Registered with device name \"%s\"!", deviceName)
                                                : "Error while registering device",
                                            Toast.LENGTH_SHORT
                                    ).show();
                                    if (!success) {
                                        ((SwitchPreference)findPreference(key)).setChecked(false);
                                        sharedPreferences.edit().putBoolean("sync_enabled", false).apply();
                                    }
                                });
                    } else {
                        Toast.makeText(
                                getActivity(),
                                String.format("Unregistering device \"%s\"...", deviceName),
                                Toast.LENGTH_SHORT
                        ).show();
                        getOneDriveClientWrapper()
                                .unregister(deviceName, (success) -> {
                                    findPreference(key).setEnabled(true);
                                    Toast.makeText(
                                            getActivity(),
                                            success
                                                ? String.format("Unregistered with device name \"%s\"!", deviceName)
                                                : "Error while unregistering device",
                                            Toast.LENGTH_SHORT
                                    ).show();
                                });
                    }
                    break;
                case "sync_device_name":
                    EditTextPreference etp = (EditTextPreference)findPreference(key);
                    etp.setSummary(deviceName);
                    if (sharedPreferences.getBoolean("sync_enabled", false)) {
                        findPreference("sync_enabled").setEnabled(false);
                        getOneDriveClientWrapper()
                                .register(deviceName, (success) -> {
                                    findPreference("sync_enabled").setEnabled(true);
                                    Toast.makeText(
                                            getActivity(),
                                            success
                                                    ? String.format("Registered with device name \"%s\"!", deviceName)
                                                    : "Error while registering device",
                                            Toast.LENGTH_SHORT
                                    ).show();
                                    if (!success) {
                                        sharedPreferences.edit().putBoolean("sync_enabled", false).apply();
                                        ((SwitchPreference)findPreference(key)).setChecked(false);
                                    }
                                });
                    }
                    ssp.setDeviceName(deviceName);
                    break;
                case "sync_subscribers":
                    ssp = (SyncSubscribersPreference)findPreference(key);
                    ssp.setSummary(ssp.getValue());
                    break;
            }
            updateAvailability();
        }

        @Override
        public boolean onPreferenceTreeClick(PreferenceScreen preferenceScreen, Preference preference) {
            if (preference.getKey() == null)
                return false;

            switch (preference.getKey()) {
                case "button_cloud_provider":
                    getOneDriveClientWrapper().init().subscribe(
                            initialized -> {
                                findPreference("sync_category").setEnabled(initialized);
                            }
                    );
                    return true;
            }
            return false;
        }

        private void updateAvailability() {
            SharedPreferences sharedPreferences = getPreferenceScreen().getSharedPreferences();
            getOneDriveClientWrapper().isInitialized().subscribe(
                    initialized -> {
                        findPreference("button_cloud_provider").setEnabled(!initialized);
                        findPreference("sync_category").setEnabled(initialized);
                        findPreference("sync_enabled").setEnabled(initialized &&
                                sharedPreferences.getString("sync_device_name", "").length() > 0 &&
                                sharedPreferences.getString("sync_subscribers", "").length() > 0
                        );
                        if (!initialized) {
                            sharedPreferences.edit().putBoolean("sync_enabled", false).apply();
                            findPreference("button_cloud_provider").setSummary(R.string.prefs_sync_messages_not_signed_in);
                        } else if (sharedPreferences.getString("sync_subscribers", "").length() <= 0) {
                            findPreference("button_cloud_provider").setSummary(R.string.prefs_sync_messages_no_subscribers);
                        } else if (!((SwitchPreference)findPreference("sync_enabled")).isChecked()) {
                            findPreference("button_cloud_provider").setSummary(R.string.prefs_sync_messages_sync_disabled);
                        } else {
                            findPreference("button_cloud_provider").setSummary("");
                        }
                    }
            );
        }

    }

}
