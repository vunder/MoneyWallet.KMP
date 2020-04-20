package ru.alexeystarchikov.moneywallet.Dagger;

import android.app.Activity;
import android.app.Application;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.preference.PreferenceManager;

import com.microsoft.appcenter.AppCenter;
import com.microsoft.appcenter.analytics.Analytics;
import com.microsoft.appcenter.crashes.AbstractCrashesListener;
import com.microsoft.appcenter.crashes.Crashes;
import com.microsoft.appcenter.crashes.model.ErrorReport;

import java.lang.ref.WeakReference;
import java.util.List;

import io.reactivex.plugins.RxJavaPlugins;
import ru.alexeystarchikov.moneywallet.BuildConfig;
import ru.alexeystarchikov.moneywallet.Dagger.Components.AppComponent;
import ru.alexeystarchikov.moneywallet.Dagger.Components.DaggerAppComponent;
import ru.alexeystarchikov.moneywallet.Dagger.Modules.AppModule;
import ru.alexeystarchikov.moneywallet.Dagger.Modules.DatabaseModule;
import ru.alexeystarchikov.moneywallet.Dagger.Modules.InternalInfrastructureModule;
import ru.alexeystarchikov.moneywallet.Dialogs.PINDialogFragment;
import ru.alexeystarchikov.moneywallet.Encryption;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Services.TransactionsSynchronizationService;
import ru.alexeystarchikov.moneywallet.Services.TransactionsWatcherService;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class App extends Application implements Application.ActivityLifecycleCallbacks {

    private AppComponent mAppComponent;
    private WeakReference<Activity> mActivity;
    private TransactionsWatcherService mTransactionsWatcherService;
    private TransactionsSynchronizationService mTransactionsSynchronizationService;

    @Override
    public void onCreate() {
        super.onCreate();

        Crashes.setListener(getCrashesListener());
        AppCenter.start(this, BuildConfig.AppCenterSecret, Analytics.class, Crashes.class);

//        if (LeakCanary.isInAnalyzerProcess(this)) {
//            // This process is dedicated to LeakCanary for heap analysis.
//            // You should not init your app in this process.
//            return;
//        }
//        LeakCanary.install(this);

        mAppComponent = DaggerAppComponent.builder()
                .appModule(new AppModule(this))
                .databaseModule(new DatabaseModule())
                .internalInfrastructureModule(new InternalInfrastructureModule())
                .build();

        //ProcessLifecycleOwner.get().getLifecycle().addObserver(new ApplicationObserver());
        registerActivityLifecycleCallbacks(this);

        // Enable RxJava assembly stack collection, to make RxJava crash reports clear and unique
        // Make sure this is called AFTER setting up any Crash reporting mechanism as Crashlytics
//        RxJava2Debug.enableRxJava2AssemblyTracking();//new String[]{"com.example.myapp", "com.example.mylibrary"});
        RxJavaPlugins.setErrorHandler(exception -> CrashesHelper.logError(exception, "setErrorHandler"));
    }

    @Override
    public void onTerminate() {
        mTransactionsSynchronizationService.destroy();
        mTransactionsWatcherService.destroy();
        unregisterActivityLifecycleCallbacks(this);
        super.onTerminate();
    }

    public Activity getActivity() {
        return mActivity != null ? mActivity.get() : null;
    }

    public AppComponent getAppComponent() {
        return mAppComponent;
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, Bundle bundle) {

    }

    private int activitiesRunning = 0;

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
        if (activitiesRunning == 0) {
            // app went from background
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(activity);
            if (preferences.getBoolean(PreferencesHelper.PASSWORD_PROTECTION, false)) {
                String pin = Encryption.decrypt(preferences.getString(PreferencesHelper.PASSWORD_PIN_VALUE, ""));
                if (StringUtils.isEmpty(pin)) {
                    preferences.edit()
                            .putBoolean(PreferencesHelper.PASSWORD_PROTECTION, false)
                            .remove(PreferencesHelper.PASSWORD_PIN_VALUE)
                            .apply();
                } else {
                    FragmentManager fragmentManager = ((AppCompatActivity) activity).getSupportFragmentManager();
                    List<Fragment> fragments = fragmentManager.getFragments();
                    if (fragments.isEmpty()) {
                        PINDialogFragment
                                .askPin(pin, false, preferences.getBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, false), fragmentManager)
                                .subscribe();
                    } else if (preferences.getBoolean(PreferencesHelper.LOCK_IN_BACKGROUND, true)) {
                        boolean hasPin = false;
                        for (Fragment fragment : fragments) {
                            hasPin = hasPin || fragment instanceof PINDialogFragment;
                        }
                        if (!hasPin) {
                            PINDialogFragment
                                    .askPin(pin, false, preferences.getBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, false), fragmentManager)
                                    .subscribe();
                        }
                    }
                }
            }
        }
        ++activitiesRunning;
        boolean restart = mActivity != null && mActivity.get() == null;
        mActivity = new WeakReference<>(activity);
        if (mTransactionsWatcherService == null) {
            mTransactionsWatcherService = new TransactionsWatcherService(this);
        }
        if (mTransactionsSynchronizationService == null) {
            mTransactionsSynchronizationService = new TransactionsSynchronizationService(this);
        } else if (restart) {
            mTransactionsSynchronizationService.restart();
        }
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        mActivity = new WeakReference<>(activity);
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {

    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
        --activitiesRunning;
//        if (activitiesRunning == 0) {
//            // app went to background
//        }
        if (mActivity.get() == activity) {
            mActivity.clear();
        }
    }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle bundle) {

    }

    @Override
    public void onActivityDestroyed(Activity activity) {
        if (activity.isTaskRoot()) {
            mActivity.clear();
        }
    }

    @NonNull
    private AbstractCrashesListener getCrashesListener() {
        return new AbstractCrashesListener() {

            @Override
            public boolean shouldAwaitUserConfirmation() {
                if (getActivity() == null)
                    return true;

                AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
                builder
                        .setTitle(R.string.crash_confirmation_dialog_title)
                        .setMessage(R.string.crash_confirmation_dialog_message)
                        .setPositiveButton(R.string.crash_confirmation_dialog_send_button, (dialog, which) -> {
                            PreferenceManager.getDefaultSharedPreferences(App.this).edit().putBoolean("crash_reports_auto_send", false).apply();
                            Crashes.notifyUserConfirmation(Crashes.SEND);
                        })
                        .setNegativeButton(R.string.crash_confirmation_dialog_not_send_button, (dialog, which) -> {
                            PreferenceManager.getDefaultSharedPreferences(App.this).edit().putBoolean("crash_reports_auto_send", false).apply();
                            Crashes.notifyUserConfirmation(Crashes.DONT_SEND);
                        })
                        .setNeutralButton(R.string.crash_confirmation_dialog_always_send_button, (dialog, which) -> {
                            PreferenceManager.getDefaultSharedPreferences(App.this).edit().putBoolean("crash_reports_auto_send", true).apply();
                            Crashes.notifyUserConfirmation(Crashes.ALWAYS_SEND);
                        });
                builder.create().show();
                return true;
            }

//            @Override
//            public Iterable<ErrorAttachmentLog> getErrorAttachments(ErrorReport report) {
//
////                /* Attach some text. */
//                ErrorAttachmentLog textLog = ErrorAttachmentLog.attachmentWithText("This is a text attachment.", "text.txt");
////
////                /* Attach app icon to test binary. */
//                Bitmap bitmap = BitmapFactory.decodeResource(getResources(), R.mipmap.ic_launcher);
//                ByteArrayOutputStream stream = new ByteArrayOutputStream();
//                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, stream);
//                byte[] bitMapData = stream.toByteArray();
//                ErrorAttachmentLog binaryLog = ErrorAttachmentLog.attachmentWithBinary(bitMapData, "icon.jpeg", "image/jpeg");
//
//                /* Return attachments as list. */
//                return Arrays.asList(textLog, binaryLog);
//            }

            @Override
            public void onBeforeSending(ErrorReport report) {
                Activity activity = getActivity();
                if (activity != null) {
                    Toast.makeText(activity, R.string.crash_before_sending, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onSendingFailed(ErrorReport report, Exception e) {
                Activity activity = getActivity();
                if (activity != null) {
                    Toast.makeText(activity, R.string.crash_sent_failed, Toast.LENGTH_SHORT).show();
                }
            }

            @SuppressWarnings("ThrowableResultOfMethodCallIgnored")
            @Override
            public void onSendingSucceeded(ErrorReport report) {
                Activity activity = getActivity();
                if (activity != null) {
                    String message = String.format("%s\nCrash ID: %s", getString(R.string.crash_sent_succeeded), report.getId());
                    if (report.getThrowable() != null) {
                        message += String.format("\nThrowable: %s", report.getThrowable().toString());
                    }
                    Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
                }
            }
        };
    }
}
