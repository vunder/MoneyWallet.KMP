package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.preference.EditTextPreference;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.preference.PreferenceScreen;
import android.support.annotation.Nullable;
import android.widget.Toast;

import com.onedrive.sdk.authentication.MSAAuthenticator;
import com.onedrive.sdk.concurrency.ICallback;
import com.onedrive.sdk.core.ClientException;
import com.onedrive.sdk.core.DefaultClientConfig;
import com.onedrive.sdk.core.IClientConfig;
import com.onedrive.sdk.extensions.IOneDriveClient;
import com.onedrive.sdk.extensions.OneDriveClient;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

import ru.alexeystarchikov.moneywallet.AppCompatPreferenceActivity;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Encryption;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class SettingsActivity extends AppCompatPreferenceActivity {

    @Override
    public void onBuildHeaders(List<Header> target) {
        loadHeadersFromResource(R.xml.preferences_headers, target);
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
                        Toast.makeText(getActivity().getApplicationContext(),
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
            getPreferenceScreen().getSharedPreferences()
                    .registerOnSharedPreferenceChangeListener(this);
        }

        @Override
        public void onPause() {
            super.onPause();
            getPreferenceScreen().getSharedPreferences()
                    .unregisterOnSharedPreferenceChangeListener(this);
        }

        @Override
        public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
            switch (key) {
                case "sync_device_name":
                    EditTextPreference etp = (EditTextPreference)findPreference(key);
                    etp.setSummary(etp.getText());
                    break;
                case "sync_subscribers":
                    SyncSubscribersPreference ssp = (SyncSubscribersPreference)findPreference(key);
                    ssp.setSummary(ssp.getValue());
            }
        }

        @Override
        public boolean onPreferenceTreeClick(PreferenceScreen preferenceScreen, Preference preference) {
            if (preference.getKey() == null)
                return false;

            switch (preference.getKey()) {
                case "button_cloud_provider":
//                    if (value.length() == 0) {
//                        String at = msaAuthenticator.getAccountInfo().getAccessToken();
//                        if (at.length() == 0) {
//                            msaAuthenticator.init();
//                        }
//                    }
                    new OneDriveClient.Builder()
                            .fromConfig(oneDriveConfig)
                            .loginAndBuildClient(getActivity(), new ICallback<IOneDriveClient>() {
                                @Override
                                public void success(IOneDriveClient oneDriveClient) {
                                    String token = oneDriveClient.getAuthenticator().getAccountInfo().getAccessToken();
                                    String sr = oneDriveClient.getAuthenticator().getAccountInfo().getServiceRoot();
                                }

                                @Override
                                public void failure(ClientException ex) {

                                }
                            });
                    return true;
            }
            return false;
        }

        final MSAAuthenticator msaAuthenticator = new MSAAuthenticator() {
            @Override
            public String getClientId() {
                return "000000004C0CA55A";
            }

            @Override
            public String[] getScopes() {
                return new String[] { "offline_access", "onedrive.readwrite" };
            }
        };

        final IClientConfig oneDriveConfig = DefaultClientConfig.createWithAuthenticator(msaAuthenticator);

    }

}
