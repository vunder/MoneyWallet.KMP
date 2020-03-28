package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreference;

import java.util.Objects;

import javax.inject.Inject;

import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.R;

public class SynchronizationPreferenceFragment extends PreferenceFragmentCompat
        implements SharedPreferences.OnSharedPreferenceChangeListener {
    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.preferences_synchronization, rootKey);

        findPreference("sync_subscribers").setSummary(getPreferenceManager().getSharedPreferences().getString("sync_subscribers", ""));
    }

    @Override
    public void onDisplayPreferenceDialog(Preference preference) {
        DialogFragment dialogFragment = null;
        if (preference instanceof SyncSubscribersPreference) {
            // Create a new instance of TimePreferenceDialogFragment with the key of the related
            // Preference
            dialogFragment = SyncSubscribersPreferenceDialogFragmentCompat.newInstance(preference.getKey());
        }

        if (dialogFragment != null) {
            // The dialog was created (it was one of our custom Preferences), show the dialog for it
            dialogFragment.setTargetFragment(this, 0);
            dialogFragment.show(getParentFragmentManager(), "android.support.v7.preference" +
                    ".PreferenceFragment.DIALOG");
        } else {
            // Dialog creation could not be handled here. Try with the super method.
            super.onDisplayPreferenceDialog(preference);
        }
    }

    @Inject
    OneDriveClientWrapper mWrapper;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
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
        getPreferenceScreen().getSharedPreferences().unregisterOnSharedPreferenceChangeListener(this);
    }

    @Override
    public boolean onPreferenceTreeClick(androidx.preference.Preference preference) {
        if ("button_cloud_provider".equals(preference.getKey())) {
            mCompositeDisposable.add(mWrapper.init().subscribe(this::updateUI));
            return true;
        }

        return super.onPreferenceTreeClick(preference);
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        final String deviceName = sharedPreferences.getString("sync_device_name", "");
        Preference key_preference = findPreference(key);
        switch (key) {
            case "sync_enabled":
                if (key_preference != null)
                    key_preference.setEnabled(false);
                if (sharedPreferences.getBoolean(key, false)) {
                    Toast.makeText(
                            getActivity(),
                            String.format("Registering device \"%s\"...", deviceName),
                            Toast.LENGTH_SHORT
                    ).show();
                    mWrapper
                            .register(deviceName, (success) -> {
                                Preference key_preference1 = findPreference(key);
                                if (key_preference1 != null)
                                    key_preference1.setEnabled(true);
                                Toast.makeText(
                                        getActivity(),
                                        success
                                                ? String.format("Registered with device name \"%s\"!", deviceName)
                                                : "Error while registering device",
                                        Toast.LENGTH_SHORT
                                ).show();
                                if (!success) {
                                    if (key_preference1 instanceof SwitchPreference)
                                        ((SwitchPreference) key_preference1).setChecked(false);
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
                                Preference key_preference1 = findPreference(key);
                                if (key_preference1 != null)
                                    key_preference1.setEnabled(true);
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
                Preference sync_preference = findPreference("sync_enabled");
                if (sharedPreferences.getBoolean("sync_enabled", false)) {
                    if (sync_preference != null) {
                        sync_preference.setEnabled(false);
                    }
                    mWrapper
                            .register(deviceName, (success) -> {
                                Preference sync_preference1 = findPreference("sync_enabled");
                                if (sync_preference1 != null)
                                    sync_preference1.setEnabled(true);
                                Toast.makeText(
                                        getActivity(),
                                        success
                                                ? String.format("Registered with device name \"%s\"!", deviceName)
                                                : "Error while registering device",
                                        Toast.LENGTH_SHORT
                                ).show();
                                if (!success) {
                                    sharedPreferences.edit().putBoolean("sync_enabled", false).apply();
                                    Preference key_preference1 = findPreference(key);
                                    if (key_preference1 instanceof SwitchPreference) {
                                        ((SwitchPreference) key_preference1).setChecked(false);
                                    }
                                }
                            });
                }
//                ssp.setDeviceName(deviceName);
                break;
            case "sync_subscribers":
                if (key_preference != null)
                    key_preference.setSummary(sharedPreferences.getString(key, ""));
                break;
        }
        updateAvailability();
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
