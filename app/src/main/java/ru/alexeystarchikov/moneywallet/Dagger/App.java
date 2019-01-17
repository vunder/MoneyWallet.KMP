package ru.alexeystarchikov.moneywallet.Dagger;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;

import com.akaita.java.rxjava2debug.RxJava2Debug;

import org.acra.ACRA;
import org.acra.BuildConfig;
import org.acra.annotation.AcraCore;

import java.lang.ref.WeakReference;

import ru.alexeystarchikov.moneywallet.Dagger.Components.AppComponent;
import ru.alexeystarchikov.moneywallet.Dagger.Components.DaggerAppComponent;
import ru.alexeystarchikov.moneywallet.Dagger.Modules.AppModule;
import ru.alexeystarchikov.moneywallet.Dagger.Modules.DatabaseModule;
import ru.alexeystarchikov.moneywallet.Dagger.Modules.InternalInfrastructureModule;

@AcraCore(buildConfigClass = BuildConfig.class)
public class App extends Application implements Application.ActivityLifecycleCallbacks {

    private AppComponent mAppComponent;
    private WeakReference<Activity> mActivity;

//    class ApplicationObserver implements LifecycleObserver {
//
//        @OnLifecycleEvent(Lifecycle.Event.ON_START)
//        void onForeground() {
//            // App goes to foreground
//        }
//
//        @OnLifecycleEvent(Lifecycle.Event.ON_STOP)
//        void onBackground() {
//            // App goes to background
//        }
//    }

    @Override
    public void onCreate() {
        super.onCreate();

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
        RxJava2Debug.enableRxJava2AssemblyTracking();//new String[]{"com.example.myapp", "com.example.mylibrary"});
    }

    @Override
    public void onTerminate() {
        unregisterActivityLifecycleCallbacks(this);
        super.onTerminate();
    }

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);

        // The following line triggers the initialization of ACRA
        ACRA.init(this);
    }

    public Activity getActivity() {
        return mActivity.get();
    }

    public AppComponent getAppComponent() {
        return mAppComponent;
    }

    @Override
    public void onActivityCreated(Activity activity, Bundle bundle) {

    }

    @Override
    public void onActivityStarted(Activity activity) {
        mActivity = new WeakReference<>(activity);
    }

    @Override
    public void onActivityResumed(Activity activity) {
        mActivity = new WeakReference<>(activity);
    }

    @Override
    public void onActivityPaused(Activity activity) {

    }

    @Override
    public void onActivityStopped(Activity activity) {

    }

    @Override
    public void onActivitySaveInstanceState(Activity activity, Bundle bundle) {

    }

    @Override
    public void onActivityDestroyed(Activity activity) {
        mActivity.clear();
    }
}
