package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.preference.EditTextPreference;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.preference.PreferenceScreen;
import android.preference.SwitchPreference;
import android.view.MenuItem;
import android.widget.Toast;

import java.util.Objects;

import javax.inject.Inject;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.preference.PreferenceFragmentCompat;

import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity;

public class SettingsActivity extends SingleFragmentActivity
        implements PreferenceFragmentCompat.OnPreferenceStartFragmentCallback {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    @Override
    protected Fragment createFragment() {
        return new SettingsFragment();
    }

    @Override
    public boolean onPreferenceStartFragment(PreferenceFragmentCompat caller, androidx.preference.Preference pref) {
        // Instantiate the new Fragment
        final Bundle args = pref.getExtras();
        final Fragment fragment = getSupportFragmentManager().getFragmentFactory().instantiate(
                getClassLoader(),
                pref.getFragment());
        fragment.setArguments(args);
        fragment.setTargetFragment(caller, 0);
        // Replace the existing Fragment with the new Fragment
        getSupportFragmentManager().beginTransaction()
                .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    public static class SynchronizationPreferenceFragment extends PreferenceFragment
            implements SharedPreferences.OnSharedPreferenceChangeListener {

        @Inject
        OneDriveClientWrapper mWrapper;
        private CompositeDisposable mCompositeDisposable = new CompositeDisposable();

        @Override
        public void onCreate(@Nullable Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);

            ((App) getActivity().getApplication()).getAppComponent().inject(this);

            addPreferencesFromResource(R.xml.preferences_synchronization);

            EditTextPreference etp = (EditTextPreference) findPreference("sync_device_name");
//            if (etp.getText() == null) {
//                etp.setText(Settings.Secure.getString(getActivity().getContentResolver(),
//                        Settings.Secure.ANDROID_ID));
//            }
            etp.setSummary(etp.getText());

            SyncSubscribersPreference ssp =
                    (SyncSubscribersPreference) findPreference("sync_subscribers");
            ssp.setSummary(ssp.getValue());
            ssp.setDeviceName(etp.getText());
        }

        @Override
        public void onDestroy() {
            if (!mCompositeDisposable.isDisposed()) {
                mCompositeDisposable.dispose();
            }
            super.onDestroy();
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

        @RequiresApi(api = Build.VERSION_CODES.M)
        @Override
        public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
            final String deviceName = sharedPreferences.getString("sync_device_name", "");
            SyncSubscribersPreference ssp =
                    (SyncSubscribersPreference) findPreference("sync_subscribers");
            switch (key) {
                case "sync_enabled":
                    findPreference(key).setEnabled(false);
                    if (sharedPreferences.getBoolean(key, false)) {
                        Toast.makeText(
                                getActivity(),
                                String.format("Registering device \"%s\"...", deviceName),
                                Toast.LENGTH_SHORT
                        ).show();
                        mWrapper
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
                                        ((SwitchPreference) findPreference(key)).setChecked(false);
                                        sharedPreferences.edit().putBoolean("sync_enabled", false).apply();
                                    }
                                });
                    } else {
                        Toast.makeText(
                                getActivity(),
                                String.format("Unregistering device \"%s\"...", deviceName),
                                Toast.LENGTH_SHORT
                        ).show();
                        mWrapper
                                .unregister(deviceName, (success) -> {
                                    findPreference(key).setEnabled(true);
                                    Context context = this.getContext();
                                    if (context == null) {
                                        context = getActivity();
                                    }
                                    Toast.makeText(
                                            context,
                                            success
                                                    ? String.format("Unregistered with device name \"%s\"!", deviceName)
                                                    : "Error while unregistering device",
                                            Toast.LENGTH_SHORT
                                    ).show();
                                });
                    }
                    break;
                case "sync_device_name":
                    EditTextPreference etp = (EditTextPreference) findPreference(key);
                    etp.setSummary(deviceName);
                    if (sharedPreferences.getBoolean("sync_enabled", false)) {
                        findPreference("sync_enabled").setEnabled(false);
                        mWrapper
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
                                        ((SwitchPreference) findPreference(key)).setChecked(false);
                                    }
                                });
                    }
                    ssp.setDeviceName(deviceName);
                    break;
                case "sync_subscribers":
                    ssp = (SyncSubscribersPreference) findPreference(key);
                    ssp.setSummary(ssp.getValue());
                    break;
            }
            updateAvailability();
        }

        @Override
        public boolean onPreferenceTreeClick(PreferenceScreen preferenceScreen, Preference preference) {
            if (preference.getKey() == null)
                return false;

            if ("button_cloud_provider".equals(preference.getKey())) {
                mCompositeDisposable.add(mWrapper.init().subscribe(this::updateUI));
                return true;
            }

            return false;
        }

        private void updateAvailability() {
            mCompositeDisposable.add(mWrapper.isInitialized().subscribe(this::updateUI));
        }

        private void updateUI(boolean initialized) {
            SharedPreferences sharedPreferences = getPreferenceScreen().getSharedPreferences();
            Preference preference = findPreference("button_cloud_provider");
            preference.setEnabled(!initialized);
            findPreference("sync_category").setEnabled(initialized);
            findPreference("sync_enabled").setEnabled(initialized &&
                    Objects.requireNonNull(sharedPreferences.getString("sync_device_name", "")).length() > 0 &&
                    Objects.requireNonNull(sharedPreferences.getString("sync_subscribers", "")).length() > 0
            );
            if (!initialized) {
                preference.setTitle(R.string.prefs_sync_cloud_provider);
                if (sharedPreferences.getBoolean("sync_enabled", false)) {
                    sharedPreferences.edit().putBoolean("sync_enabled", false).apply();
                }
                findPreference("button_cloud_provider").setSummary(R.string.prefs_sync_messages_not_signed_in);
            } else {
                preference.setTitle(getString(R.string.prefs_sync_cloud_provider) + " (OneDrive)");
                if (Objects.requireNonNull(sharedPreferences.getString("sync_subscribers", "")).length() <= 0) {
                    findPreference("button_cloud_provider").setSummary(R.string.prefs_sync_messages_no_subscribers);
                } else if (!((SwitchPreference) findPreference("sync_enabled")).isChecked()) {
                    findPreference("button_cloud_provider").setSummary(R.string.prefs_sync_messages_sync_disabled);
                } else {
                    findPreference("button_cloud_provider").setSummary("");
                }
            }
        }

    }

}
