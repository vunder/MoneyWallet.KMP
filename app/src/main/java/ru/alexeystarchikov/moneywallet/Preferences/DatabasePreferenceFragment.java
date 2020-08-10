package ru.alexeystarchikov.moneywallet.Preferences;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.ActivityResultRegistry;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreference;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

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
import java.util.concurrent.ExecutionException;

import javax.inject.Inject;

import io.reactivex.disposables.Disposable;
import ru.alexeystarchikov.moneywallet.BuildConfig;
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Encryption;
import ru.alexeystarchikov.moneywallet.MainActivity;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Services.BackupWorker;
import ru.alexeystarchikov.moneywallet.Services.DatabaseMaintenanceWorker;
import ru.alexeystarchikov.moneywallet.helpers.AppHelper;
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper;
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper;
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class DatabasePreferenceFragment extends PreferenceFragmentCompat {
    @Inject
    MoneyWalletDatabase mDatabase;
    @Inject
    OneDriveClientWrapper mWrapper;

    private Disposable mBackupDisposable;
    private Disposable mRestoreDisposable;
    private ContentLifecycleObserver observer;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            observer = new ContentLifecycleObserver(
                    getActivity().getActivityResultRegistry(),
                    this::restoreDatabaseFromUri
            );
            getLifecycle().addObserver(observer);
        }

        if (!mDatabase.getAccountDao().hasItems()) {
            disableAccountSensitive("database_export_excel");
            disableAccountSensitive("database_export_csv");
            disableAccountSensitive("run_database_check");
        }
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

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.preferences_database, rootKey);
    }

    @Override
    public void onDisplayPreferenceDialog(Preference preference) {
        DialogFragment dialogFragment = null;
        if (preference instanceof DatabaseResetPreference) {
            // Create a new instance of TimePreferenceDialogFragment with the key of the related
            // Preference
            dialogFragment = DatabaseResetPreferenceDialogFragmentCompat.newInstance(preference.getKey());
        } else if (preference instanceof DatabaseExcelExportPreference && getContext() != null) {
            if (PreferencesHelper.isProVersion(getContext()))
                dialogFragment = DatabaseExcelExportPreferenceDialogFragmentCompat.newInstance(preference.getKey());
            else
                return;
        } else if (preference instanceof DatabaseCsvExportPreference && getContext() != null) {
            if (PreferencesHelper.isProVersion(getContext()))
                dialogFragment = DatabaseCsvExportPreferenceDialogFragmentCompat.newInstance(preference.getKey());
            else
                return;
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

    @SuppressLint("RestrictedApi")
    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        Activity activity = getActivity();
        if (activity == null || preference.getKey() == null)
            return super.onPreferenceTreeClick(preference);

        switch (preference.getKey()) {
            case "button_database_backup":
                new AlertDialog.Builder(activity)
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
                observer.getContent();
//                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
//                intent.setType("*/*");
//                intent.addCategory(Intent.CATEGORY_OPENABLE);
//                try {
//                    activity.startActivityForResult(
//                            Intent.createChooser(intent, "Select database backup"),
//                            FILE_SELECT_CODE);
//                } catch (android.content.ActivityNotFoundException ex) {
//                    // Potentially direct the user to the Market with a Dialog
//                    Toast.makeText(activity,
//                            R.string.prefs_database_restore_install_file_manager,
//                            Toast.LENGTH_SHORT
//                    ).show();
//                }
                return true;
            case "button_database_shrink":
                long oldLength = activity.getDatabasePath("moneywallet.sqlite").length();
                mDatabase.getOpenHelper().getWritableDatabase().execSQL("VACUUM;");
                long newLength = activity.getDatabasePath("moneywallet.sqlite").length();
                refreshShrink();

                Toast
                        .makeText(
                                activity,
                                activity.getString(R.string.prefs_database_shrink_complete, (oldLength - newLength) / 1024d),
                                Toast.LENGTH_LONG)
                        .show();
                return true;
            case "database_export_excel":
            case "database_export_csv":
                if (!PreferencesHelper.isProVersion(activity)) {
                    new AlertDialog.Builder(activity)
                            .setTitle(preference.getKey().equals("database_export_csv") ? R.string.prefs_database_export_csv_title : R.string.prefs_database_export_excel_title)
                            .setMessage(preference.getKey().equals("database_export_csv") ? R.string.prefs_database_export_csv_not_available : R.string.prefs_database_export_excel_not_available)
                            .setPositiveButton(R.string.prefs_purchase, (di, w) -> new BillingHelper(activity)
                                    .setOnPurchaseListener(x -> {
                                        if (x)
                                            preference.performClick();
                                    })
                                    .purchaseProVersion())
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .show();
                }
                return true;
            case "run_database_check":
                Data inputData = new Data.Builder()
                        .putBoolean(DatabaseMaintenanceWorker.IS_MANUAL_LAUNCH, true)
                        .build();
                OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(DatabaseMaintenanceWorker.class)
                        .setInputData(inputData)
                        .build();
                WorkManager.getInstance(activity).enqueueUniqueWork(DatabaseMaintenanceWorker.JOB_UNIQUE_NAME + ".ONCE", ExistingWorkPolicy.REPLACE, request);
                return true;
        }
        return super.onPreferenceTreeClick(preference);
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshLastAutoBackup();
        refreshShrink();
    }

    private byte[] prepareDatabaseBackup() {
        if (getActivity() == null)
            return null;

        PreferencesHelper.backupValues(getActivity(), mDatabase.getOptionDao());
        mDatabase.getOpenHelper().getWritableDatabase().execSQL("VACUUM;");
        InputStream is;
        byte[] data = null;
        try {
            is = new FileInputStream(getActivity().getDatabasePath("moneywallet.sqlite"));
            data = Encryption.encrypt(is);
            is.close();
        } catch (Exception e) {
            CrashesHelper.logError(e, "DatabasePreferenceFragment.prepareDatabaseBackup");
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
            Toast.makeText(getActivity(), "Error while preparing database backup for OneDrive", Toast.LENGTH_LONG).show();
            return;
        }
        Toast toast = Toast.makeText(getActivity(), "Upload progress: 0%%", Toast.LENGTH_SHORT);
        mBackupDisposable = mWrapper
                .sendBackup(data, new SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.getDefault()).format(Calendar.getInstance(Locale.getDefault()).getTime()) + ".sqlite")
                .subscribe(
                        o -> {
                            toast.setText("Upload progress: " + o + "%");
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

        if (getActivity() == null)
            return;

        File backupFolder = new File(getActivity().getFilesDir().getPath() + "/backups");
        if (!backupFolder.exists()) {
            if (!backupFolder.mkdir()) {
                return;
            }
        } else {
            File[] files = backupFolder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (!file.delete()) {
                        Log.e(this.getClass().getSimpleName(), "Not able to delete file " + file.getName());
                    }
                }
            }
        }

        try {
            byte[] data = prepareDatabaseBackup();
            if (data == null || data.length <= 0) {
                Toast.makeText(getActivity(), "Error while preparing database backup for other app", Toast.LENGTH_LONG).show();
                return;
            }
            FileOutputStream os = new FileOutputStream(backupFolder.getPath() + "/" + filename);
            os.write(data, 0, data.length);
            os.close();
        } catch (Exception e) {
            CrashesHelper.logError(e, "DatabasePreferenceFragment.backupToOtherApp");
            return;
        }

        File file = new File(backupFolder, filename);
        shareIntent.putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(getActivity(), BuildConfig.APPLICATION_ID, file));
        startActivity(Intent.createChooser(shareIntent, getResources().getText(R.string.prefs_database_backup_select_target_title)));
    }

    private void restoreDatabaseFromUri(Uri uri) {
        // Get the Uri of the selected file
        if (uri != null && getActivity() != null) {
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
                    os = new FileOutputStream(getActivity().getDatabasePath("temp.sqlite"));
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
                CrashesHelper.logError(e, "DatabasePreferenceFragment.restoreDatabaseFromIntent");
            } finally {
                try {
                    if (is != null) {
                        is.close();
                    }
                } catch (IOException e) {
                    CrashesHelper.logError(e, "DatabasePreferenceFragment.restoreDatabaseFromIntent.is-close");
                }
                try {
                    if (os != null) {
                        os.close();
                    }
                    restored = true;
                } catch (IOException e) {
                    CrashesHelper.logError(e, "DatabasePreferenceFragment.restoreDatabaseFromIntent.os-close");
                }
            }
            if (restored) {
                if (DatabaseHelper.checkDatabase(getActivity(), "temp.sqlite")) {
                    mDatabase.close();
                    SQLiteDatabase.deleteDatabase(getActivity().getDatabasePath("moneywallet.sqlite"));
                    //noinspection ResultOfMethodCallIgnored
                    getActivity().getDatabasePath("temp.sqlite").renameTo(getActivity().getDatabasePath("moneywallet.sqlite"));
                    PreferencesHelper.readyToRestore(getActivity());

                    Toast.makeText(getActivity(),
                            R.string.prefs_restore_restore_success,
                            Toast.LENGTH_LONG
                    ).show();

                    AppHelper.triggerRebirth(getActivity(), MainActivity.class);
                } else {
                new AlertDialog.Builder(getActivity())
                        .setTitle(R.string.prefs_database_section_restoring)
                        .setMessage(R.string.prefs_restore_restore_error)
                        .setPositiveButton(R.string.dialog_ok, null)
                        .create()
                        .show();
                    // Toast.makeText(getActivity(),
                    //         R.string.prefs_restore_restore_error,
                    //         Toast.LENGTH_LONG
                    // ).show();
                }
                SQLiteDatabase.deleteDatabase(getActivity().getDatabasePath("temp.sqlite"));
            }
        }
    }

    private void refreshShrink() {
        Preference preference = findPreference("button_database_shrink");
        if (preference != null && getActivity() != null)
            preference.setSummary(getString(R.string.prefs_database_shrink_description, getActivity().getDatabasePath("moneywallet.sqlite").length() / 1024d));
    }

    private void refreshLastAutoBackup() {
        if (getContext() == null)
            return;
        SwitchPreference preference = findPreference("auto_backup");
        if (preference == null)
            return;
        if (!preference.isChecked()) {
            preference.setSummary(null);
            return;
        }

        try {
            List<WorkInfo> info = WorkManager.getInstance(getContext()).getWorkInfosForUniqueWork(BackupWorker.JOB_UNIQUE_NAME).get();
            if (!info.isEmpty()) {
                long timeStamp = info.get(0).getOutputData().getLong(BackupWorker.LAST_EXECUTED_TIME, -1);
                if (timeStamp <= 0) {
                    SharedPreferences preferences = getContext().getSharedPreferences(BackupWorker.class.getSimpleName(), Context.MODE_PRIVATE);
                    if (!preferences.getBoolean(BackupWorker.IS_PROGRESS, false) && preferences.getBoolean(BackupWorker.IS_SUCCESS, false)) {
                        timeStamp = preferences.getLong(BackupWorker.LAST_EXECUTED_TIME, -1);
                    }
                }
                if (timeStamp <= 0) {
                    preference.setSummary(null);
                } else {
                    Calendar calendar = Calendar.getInstance(Locale.getDefault());
                    calendar.setTimeInMillis(timeStamp);
                    preference.setSummary(SimpleDateFormat.getDateTimeInstance().format(calendar.getTime()));
                }
            } else {
                preference.setSummary(null);
            }
        } catch (ExecutionException | InterruptedException ignored) {
            preference.setSummary(null);
        }
    }

    private void disableAccountSensitive(String preferenceKey) {
        Preference preference = findPreference(preferenceKey);
        if (preference != null) {
            preference.setEnabled(false);
            preference.setSummary(R.string.prefs_database_export_not_available_without_accounts);
        }
    }

    static class ContentLifecycleObserver implements DefaultLifecycleObserver {
        private ActivityResultRegistry registry;
        private ActivityResultCallback<Uri> callback;
        private ActivityResultLauncher<String> launcher;

        ContentLifecycleObserver(ActivityResultRegistry registry, ActivityResultCallback<Uri> callback) {
            this.registry = registry;
            this.callback = callback;
        }

        @Override
        public void onCreate(@NonNull LifecycleOwner owner) {
            launcher = registry.register(this.getClass().getSimpleName() + ".DBPrefsGetContent", owner, new ActivityResultContracts.GetContent(), callback);
        }

        void getContent() {
            launcher.launch("*/*");
        }
    }
}
