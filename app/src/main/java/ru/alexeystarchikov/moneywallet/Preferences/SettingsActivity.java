package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.preference.EditTextPreference;
import android.preference.Preference;
import android.preference.PreferenceFragment;
import android.preference.PreferenceScreen;
import android.preference.SwitchPreference;
import android.util.Log;
import android.view.MenuItem;
import android.widget.Toast;

import com.anjlab.android.iab.v3.BillingProcessor;
import com.anjlab.android.iab.v3.Constants;
import com.anjlab.android.iab.v3.TransactionDetails;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import javax.inject.Inject;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;

import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.disposables.Disposable;
import ru.alexeystarchikov.moneywallet.AppAboutActivity;
import ru.alexeystarchikov.moneywallet.AppCompatPreferenceActivity;
import ru.alexeystarchikov.moneywallet.BuildConfig;
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Encryption;
import ru.alexeystarchikov.moneywallet.MainActivity;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity;
import ru.alexeystarchikov.moneywallet.helpers.AppHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class SettingsActivity extends SingleFragmentActivity
        implements BillingProcessor.IBillingHandler, PreferenceFragmentCompat.OnPreferenceStartFragmentCallback {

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

    private static final String TAG = SettingsActivity.class.getSimpleName();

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

    //    @Override
//    public void onBuildHeaders(List<Header> target) {
//        loadHeadersFromResource(R.xml.preferences_headers, target);
//        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
//        //Do not add "purchase" is case there is no info in options
//        //It means that purchase history processing failed in the main activity
//        if (preferences.contains(PreferencesHelper.PRO_VERSION_AVAILABILITY) &&
//                !preferences.getBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, false) &&
//                BillingProcessor.isIabServiceAvailable(this)) {
//            Header header = new Header();
//            header.titleRes = R.string.prefs_purchase;
//            header.summaryRes = R.string.prefs_purchase_description;
//            header.iconRes = R.drawable.ic_shopping_cart_black_24dp;
//            target.add(target.size() - 2, header);
//        }
//    }
//
//    @Override
//    protected boolean isValidFragment(String fragmentName) {
//        return PreferenceFragment.class.getName().equals(fragmentName)
//                || ApplicationPreferenceFragment.class.getName().equals(fragmentName)
//                || TransactionsPreferenceFragment.class.getName().equals(fragmentName)
//                || DatabasePreferenceFragment.class.getName().equals(fragmentName)
//                || SynchronizationPreferenceFragment.class.getName().equals(fragmentName);
//    }
//
//    @Override
//    public void onHeaderClick(Header header, int position) {
//        if (header.titleRes == R.string.prefs_purchase) {
//            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
//            if (preferences.getBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, false)) {
//                Toast.makeText(this, "Already bought this", Toast.LENGTH_SHORT).show();
//            } else {
//                billingProcessor = new BillingProcessor(this, BuildConfig.GooglePlayLicenseKey, this);
//            }
//        } else if (header.titleRes == R.string.prefs_synchronization) {
//            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
//            if (BuildConfig.DEBUG || preferences.getBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, false)) {
//                super.onHeaderClick(header, position);
//            } else {
//                new AlertDialog.Builder(this)
//                        .setMessage(R.string.prefs_purchase_unlock_sync)
//                        .setTitle(R.string.prefs_purchase_unlock_title)
//                        .setPositiveButton(R.string.dialog_purchase, (dialogInterface, what) -> billingProcessor = new BillingProcessor(this, BuildConfig.GooglePlayLicenseKey, this))
//                        .setNegativeButton(R.string.dialog_no, null)
//                        .show();
//            }
//        } else if (header.titleRes == R.string.prefs_about) {
//            startActivity(AppAboutActivity.newIntent(this));
//        } else {
//            super.onHeaderClick(header, position);
//        }
//    }

    private BillingProcessor billingProcessor;

    @Override
    protected void onDestroy() {
        if (billingProcessor != null) {
            billingProcessor.release();
        }
        super.onDestroy();
    }

    @Override
    public void onBillingInitialized() {
        if (!billingProcessor.purchase(this, PreferencesHelper.PRO_VERSION))
            Toast.makeText(this, "purchase error", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBillingError(int errorCode, @Nullable Throwable error) {
        if (errorCode == Constants.BILLING_RESPONSE_RESULT_ITEM_ALREADY_OWNED) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
            preferences.edit()
                    .putBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, true)
                    .apply();
        } else if (errorCode != Constants.BILLING_RESPONSE_RESULT_SERVICE_UNAVAILABLE &&
                errorCode != Constants.BILLING_RESPONSE_RESULT_DEVELOPER_ERROR) {
            Toast.makeText(getBaseContext(), "Purchase error " + errorCode, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onProductPurchased(String productId, TransactionDetails details) {
        if (productId.equals(PreferencesHelper.PRO_VERSION)) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
            preferences.edit().putBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, true).apply();
        } else {
            Toast.makeText(getBaseContext(), "Purchased " + productId + " product", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onPurchaseHistoryRestored() {
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (billingProcessor == null || !billingProcessor.handleActivityResult(requestCode, resultCode, data)) {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

//    public static class ApplicationPreferenceFragment extends PreferenceFragment {
//
//        @Override
//        public void onCreate(@Nullable Bundle savedInstanceState) {
//            super.onCreate(savedInstanceState);
//
//            addPreferencesFromResource(R.xml.preferences_application);
//        }
//    }

    public static class TransactionsPreferenceFragment extends PreferenceFragment {

        @Override
        public void onCreate(@Nullable Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);

            addPreferencesFromResource(R.xml.preferences_transactions);
        }
    }

    public static class DatabasePreferenceFragment extends PreferenceFragment {

        @Inject
        MoneyWalletDatabase mDatabase;
        @Inject
        OneDriveClientWrapper mWrapper;
        private Disposable mBackupDisposable;
        private Disposable mRestoreDisposable;

        @Override
        public void onCreate(@Nullable Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);

            if (getActivity() != null) {
                ((App) getActivity().getApplication()).getAppComponent().inject(this);
            }

            addPreferencesFromResource(R.xml.preferences_database);
        }

        @Override
        public void onDestroy() {
            if (mBackupDisposable != null && !mBackupDisposable.isDisposed()) {
                mBackupDisposable.dispose();
                mBackupDisposable = null;
            }
            if (mRestoreDisposable != null && !mRestoreDisposable.isDisposed()) {
                mRestoreDisposable.dispose();
                mRestoreDisposable = null;
            }
            super.onDestroy();
        }

        private static final int FILE_SELECT_CODE = 10;

        @Override
        public boolean onPreferenceTreeClick(PreferenceScreen preferenceScreen, Preference preference) {
            if (preference.getKey() != null) {
                switch (preference.getKey()) {
                    case "button_database_backup":
                        new AlertDialog.Builder(getActivity())
                                .setTitle(R.string.prefs_database_backup_select_target_title)
                                .setSingleChoiceItems(R.array.prefs_database_backup_target, -1, (dialogInterface, what) -> {
                                    if (what == 0) {
                                        backupToOneDrive();
                                    } else {
                                        backupToOtherApp();
                                    }
                                    dialogInterface.dismiss();
                                })
                                .create()
                                .show();
                        return true;
                    case "button_database_restore":
                        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                        intent.setType("*/*");
                        intent.addCategory(Intent.CATEGORY_OPENABLE);
                        try {
                            startActivityForResult(
                                    Intent.createChooser(intent, ""),
                                    FILE_SELECT_CODE);
                        } catch (android.content.ActivityNotFoundException ex) {
                            // Potentially direct the user to the Market with a Dialog
                            Toast.makeText(getActivity(),
                                    R.string.prefs_database_restore_install_file_manager,
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                        return true;
                    case "button_database_shrink":
                        long oldLength = getActivity().getDatabasePath("moneywallet.sqlite").length();
                        mDatabase.getOpenHelper().getWritableDatabase().execSQL("VACUUM;");
                        long newLength = getActivity().getDatabasePath("moneywallet.sqlite").length();
                        refreshShrink();

                        Toast
                                .makeText(
                                        getActivity(),
                                        getActivity().getString(R.string.prefs_database_shrink_complete, (oldLength - newLength) / 1024d),
                                        Toast.LENGTH_LONG)
                                .show();
                        return true;
                }
            }
            return false;
        }

        @Override
        public void onActivityResult(int requestCode, int resultCode, Intent data) {
            if (resultCode == RESULT_OK) {
                if (requestCode == FILE_SELECT_CODE) {
                    restoreDatabaseFromIntent(data);
                }
            }
            super.onActivityResult(requestCode, resultCode, data);
        }

        @Override
        public void onResume() {
            super.onResume();
            refreshShrink();
        }

        private byte[] prepareDatabaseBackup() {
            PreferencesHelper.backupValues(getActivity(), mDatabase.getOptionDao());
            mDatabase.getOpenHelper().getWritableDatabase().execSQL("VACUUM;");
            InputStream is;
            byte[] data = null;
            try {
                is = new FileInputStream(getActivity().getDatabasePath("moneywallet.sqlite"));
                data = Encryption.encrypt(is);
                is.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
            return data;
        }

        private void backupToOneDrive() {
            if (mBackupDisposable != null && !mBackupDisposable.isDisposed()) {
                mBackupDisposable.dispose();
                mBackupDisposable = null;
            }
            byte[] data = prepareDatabaseBackup();
            if (data == null || data.length <= 0) {
                Toast.makeText(getActivity(), "Error while decrypting backup", Toast.LENGTH_LONG).show();
                return;
            }
            Toast toast = Toast.makeText(getActivity(), "Upload progress: 0%", Toast.LENGTH_SHORT);
            mBackupDisposable = mWrapper
                    .sendBackup(data, new SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.getDefault()).format(Calendar.getInstance(Locale.getDefault()).getTime()) + ".sqlite")
                    .subscribe(
                            o -> {
                                Log.d("Upload progress", o.toString());
                                toast.setText(String.format(Locale.getDefault(), "Upload progress: %d", o));
                                toast.show();
                            },
                            error -> {
                                toast.cancel();
                                Toast.makeText(getActivity(),
                                        "Upload error\n" + error.getMessage(),
                                        Toast.LENGTH_SHORT
                                ).show();
                            },
                            () -> {
                                toast.cancel();
                                mBackupDisposable.dispose();
                                mBackupDisposable = null;
                                Toast.makeText(getActivity(),
                                        R.string.prefs_backup_backup_success,
                                        Toast.LENGTH_SHORT
                                ).show();
                            }
                    );
        }

        private void backupToOtherApp() {
            Intent shareIntent = new Intent();
            shareIntent.setAction(Intent.ACTION_SEND);
            String filename = new SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.getDefault()).format(Calendar.getInstance(Locale.getDefault()).getTime()) + ".sqlite";
            shareIntent.setType("application/octet-stream");

            File backupFolder = new File(getActivity().getFilesDir().getPath() + "/backups");
            if (!backupFolder.exists()) {
                if (!backupFolder.mkdir()) {
                    return;
                }
            } else {
                for (File file : backupFolder.listFiles()) {
                    if (!file.delete()) {
                        Log.e(TAG, "Not able to delete file " + file.getName());
                    }
                }
            }

            try {
                byte[] data = prepareDatabaseBackup();
                FileOutputStream os = new FileOutputStream(backupFolder.getPath() + "/" + filename);
                os.write(data, 0, data.length);
                os.close();
            } catch (Exception e) {
                e.printStackTrace();
                return;
            }

            File file = new File(backupFolder, filename);
            shareIntent.putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(getActivity(), BuildConfig.APPLICATION_ID, file));
            startActivity(Intent.createChooser(shareIntent, getResources().getText(R.string.prefs_database_backup_select_target_title)));
        }

        private void restoreDatabaseFromIntent(Intent data) {
            // Get the Uri of the selected file
            Uri uri = data.getData();
            if (uri != null) {
//                            if (mRestoreDisposable != null && !mRestoreDisposable.isDisposed()) {
//                                mRestoreDisposable.dispose();
//                                mRestoreDisposable = null;
//                            }
//                            Toast toast = Toast.makeText(getActivity(), "Restore progress: 0%", Toast.LENGTH_SHORT);
//                            mDatabase.getOpenHelper().close();
//                            mRestoreDisposable = Observable.fromCallable(() -> getActivity().getContentResolver().openInputStream(uri))
//                                    .flatMap(is -> Observable.create(s -> {
//                                        Activity activity = getActivity();
//                                        if (activity != null) {
//                                            OutputStream os = new FileOutputStream(activity.getDatabasePath("moneywallet.sqlite"));
//                                            byte[] header = new byte[15];
//                                            long offset = is.read(header, 0, header.length);
//                                            is.skip(-offset);
//                                            if (!new String(header).equals("SQLite format 3")) {
//                                                //No SQLite header - decrypting
//                                                Encryption.decrypt(is, os, s::onNext);
//                                            } else {
//                                                //SQLite header - coping file "as is"
//                                                byte[] buffer = new byte[4 * 1024]; // or other buffer size
//                                                int read;
//                                                int written = 0;
//                                                float lenght = is.available();
//                                                while ((read = is.read(buffer)) != -1) {
//                                                    s.onNext(written / lenght);
//                                                    os.write(buffer, 0, read);
//                                                    written += read;
//                                                }
//                                                s.onNext(1f);
//                                                os.flush();
//                                            }
//                                            os.close();
//                                            is.close();
//                                            s.onComplete();
//                                        } else {
//                                            s.onError(new NullPointerException("Cannot get activity"));
//                                        }
//                                    }))
//                                    .subscribeOn(Schedulers.io())
//                                    .map(f -> (int) ((float) f * 100))
//                                    .distinctUntilChanged()
//                                    .observeOn(AndroidSchedulers.mainThread())
//                                    .subscribe(
//                                            o -> {
//                                                Log.d("Restore progress", o.toString());
//                                                toast.setText(String.format(Locale.getDefault(), "Restore progress: %d", (int) o));
//                                                toast.show();
//                                            },
//                                            error -> {
//                                                toast.cancel();
//                                                Toast.makeText(getActivity(),
//                                                        "Restore error\n" + error.getMessage(),
//                                                        Toast.LENGTH_SHORT
//                                                ).show();
//                                            },
//                                            () -> {
//                                                PreferencesHelper.restoreValues(getActivity(),
//                                                        mDatabase.getOptionDao().getAll()
//                                                );
//                                                toast.cancel();
//                                                mRestoreDisposable.dispose();
//                                                mRestoreDisposable = null;
//                                                Toast.makeText(getActivity(),
//                                                        R.string.prefs_restore_restore_success,
//                                                        Toast.LENGTH_SHORT
//                                                ).show();
//                                            }
//                                    );
                InputStream is = null;
                OutputStream os = null;
                boolean restored = false;
                try {
                    mDatabase.close();
                    is = getActivity().getContentResolver().openInputStream(uri);
                    if (is != null) {
                        SQLiteDatabase.deleteDatabase(getActivity().getDatabasePath("moneywallet.sqlite"));
                        os = new FileOutputStream(getActivity().getDatabasePath("moneywallet.sqlite"));
                        byte[] header = new byte[15];
                        int read = is.read(header, 0, header.length);
                        if (is.markSupported()) {
                            is.reset();
                        } else {
                            is.close();
                            is = getActivity().getContentResolver().openInputStream(uri);
                        }
                        if (is != null && read > 0) {
                            if (!new String(header).equals("SQLite format 3")) {
                                //No SQLite header - decrypting
                                Encryption.decrypt(is, os);
                            } else {
                                //SQLite header - coping file "as is"
                                os.write(header, 0, header.length);
                                byte[] buffer = new byte[4 * 1024]; // or other buffer size
                                while ((read = is.read(buffer)) != -1) {
                                    os.write(buffer, 0, read);
                                }
                                os.flush();
                            }
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    try {
                        if (is != null) {
                            is.close();
                        }
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                    try {
                        if (os != null) {
                            os.close();
                        }
                        restored = true;
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
                if (restored) {
                    PreferencesHelper.readyToRestore(getActivity());

                    Toast.makeText(getActivity(),
                            R.string.prefs_restore_restore_success,
                            Toast.LENGTH_LONG
                    ).show();

                    AppHelper.triggerRebirth(getActivity(), MainActivity.class);
                }
            }
        }

        private void refreshShrink() {
            findPreference("button_database_shrink").setSummary(getString(R.string.prefs_database_shrink_description, getActivity().getDatabasePath("moneywallet.sqlite").length() / 1024d));
        }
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
