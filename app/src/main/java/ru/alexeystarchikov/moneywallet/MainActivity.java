package ru.alexeystarchikov.moneywallet;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Bundle;
import android.os.Handler;
import android.preference.PreferenceManager;
import android.support.design.widget.BottomNavigationView;
import android.support.v4.app.Fragment;
import android.support.v4.app.FragmentManager;
import android.support.v4.app.FragmentTransaction;
import android.support.v4.app.TaskStackBuilder;
import android.support.v7.app.AppCompatActivity;
import android.util.DisplayMetrics;
import android.view.Menu;
import android.view.MenuItem;

import java.io.File;
import java.lang.ref.WeakReference;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import io.reactivex.Observable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import ru.alexeystarchikov.moneywallet.Cloud.Models.LocationModel;
import ru.alexeystarchikov.moneywallet.Cloud.Models.TransactionModel;
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.Dao.AccountDao;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;
import ru.alexeystarchikov.moneywallet.Preferences.SettingsActivity;
import ru.alexeystarchikov.moneywallet.Services.SynchronizationService;
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper;
import ru.alexeystarchikov.moneywallet.helpers.PermissionsHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class MainActivity extends AppCompatActivity implements SharedPreferences.OnSharedPreferenceChangeListener {

    private static final String TAG = MainActivity.class.getSimpleName();
    private static final String SELECTED_TAB_ID = "SELECTED_TAB_ID";
    private static final int REQUEST_ERROR = 0;

    private boolean changeCurrentTab(int id) {
        switch (id) {
            case R.id.main_navigation_review:
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container_main, ReviewFragment.newInstance())
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                        .commit();
                return true;
            case R.id.main_navigation_accounts:
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container_main, AccountListFragment.newInstance())
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                        .commit();
                return true;
            case R.id.main_navigation_budgets:
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container_main, BudgetListFragment.newInstance())
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                        .commit();
                return true;
            case R.id.main_navigation_schedule:
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container_main, ScheduledTransactionListFragment.newInstance())
                        .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                        .commit();
                return true;
        }
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        PreferencesHelper.fillDefaultValues(getApplicationContext());
        AppThemeHelper.changeTheme(this);
        AppLanguageHelper.changeLanguage(this);

        setContentView(R.layout.activity_main);

        PreferenceManager.getDefaultSharedPreferences(getApplicationContext())
                .registerOnSharedPreferenceChangeListener(this);

        BottomNavigationView navigation = findViewById(R.id.main_navigation);
        navigation.setOnNavigationItemSelectedListener(menuItem -> changeCurrentTab(menuItem.getItemId()));

        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey(SELECTED_TAB_ID)) {
                changeCurrentTab(savedInstanceState.getInt(SELECTED_TAB_ID));
            }
        }
        if (getSupportFragmentManager().getFragments().size() == 0) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .add(R.id.fragment_container_main, ReviewFragment.newInstance())
                    .commit();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        FragmentManager fragmentManager = getSupportFragmentManager();
        List<Fragment> fragments = fragmentManager.getFragments();
        if (fragments.size() > 0) {
            Class fragmentClass = fragments.get(0).getClass();
            if (fragmentClass == ReviewFragment.class) {
                outState.putInt(SELECTED_TAB_ID, R.id.main_navigation_review);
            } else if (fragmentClass == AccountListFragment.class) {
                outState.putInt(SELECTED_TAB_ID, R.id.main_navigation_accounts);
            } else if (fragmentClass == BudgetListFragment.class) {
                outState.putInt(SELECTED_TAB_ID, R.id.main_navigation_budgets);
            } else if (fragmentClass == ScheduledTransactionListFragment.class) {
                outState.putInt(SELECTED_TAB_ID, R.id.main_navigation_schedule);
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_top_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.main_top_menu_currencies:
                Intent currenciesIntent = new Intent(this, CurrencyListActivity.class);
                startActivity(currenciesIntent);
                return true;
            case R.id.main_top_menu_settings:
                Intent settingsIntent = new Intent(this, SettingsActivity.class);
                startActivity(settingsIntent);
                return true;

            default:
                return super.onOptionsItemSelected(item);
        }
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        switch (key) {
            case "app_theme":
                //Recreating app main activity when changing theme
                TaskStackBuilder.create(this)
                        .addNextIntent(new Intent(this, MainActivity.class))
                        .addNextIntent(this.getIntent())
                        .startActivities();
                break;
            case "app_language":
                Resources res = getResources();
                DisplayMetrics dm = res.getDisplayMetrics();
                Configuration conf = res.getConfiguration();
                String lang = sharedPreferences.getString(key, "Default");
                conf.locale = !lang.equals("Default") ? new Locale(lang) : Resources.getSystem().getConfiguration().locale;
                res.updateConfiguration(conf, dm);
                TaskStackBuilder.create(this)
                        .addNextIntent(new Intent(this, MainActivity.class))
                        .addNextIntent(this.getIntent())
                        .startActivities();
                break;
            case "sync_enabled":
                if (sharedPreferences.getBoolean(key, false)) {
                    querySynchronization();
                }
                break;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        PermissionsHelper.requestPermissions(this);

//        GoogleApiAvailability apiAvailability = GoogleApiAvailability.getInstance();
//        int errorCode = apiAvailability.isGooglePlayServicesAvailable(this);
//        if (errorCode != ConnectionResult.SUCCESS) {
//            Dialog errorDialog = apiAvailability
//                    .getErrorDialog(this, errorCode, REQUEST_ERROR,
//                            dialogInterface -> {
//                                finish();
//                            });
//            errorDialog.show();
//        }

        mActivity = new WeakReference<MainActivity>(this);
        new Handler().postDelayed(this::querySynchronization, 3000);
    }

    private void querySynchronization() {
        if (PreferenceManager.getDefaultSharedPreferences(this).getBoolean("sync_enabled", false)) {
            Handler handler = new Handler();
            handler.postDelayed(this::processSynchronization, 30 * 1000);
        }
    }

    private WeakReference<MainActivity> mActivity;

    private void updateAccountBalance(AccountDao dao, int accountId, BigDecimal amount) {
        Account account = dao.get(accountId);
        if (account.getBalance() == null) {
            account.setBalance(BigDecimal.valueOf(dao.getBalance(accountId)));
        }
        account.setBalance(account.getBalance().add(amount));
        dao.update(account);
    }

    private void processSynchronization() {
        if (mActivity.get() == null)
            return;
        OneDriveClientWrapper wrapper = OneDriveClientWrapper.getInstance(mActivity.get());
        if (!wrapper.isSyncEnabled()) {
            return;
        }
        if (!wrapper.isNetworkEnabled() && wrapper.isSyncEnabled()) {
            querySynchronization();
            return;
        }
        wrapper.init().subscribe(
                initialized -> {
                    if (mActivity.get() == null)
                        return;
                    SynchronizationService service = SynchronizationService.getInstance(mActivity.get());
                    Observable<byte[]> dataObservable = null;
                    for (String subscriber : service.getSubsribers()) {
                        Observable<byte[]> observable = wrapper.getTransactions(subscriber);
                        if (dataObservable == null) {
                            dataObservable = observable;
                        } else {
                            dataObservable = dataObservable.mergeWith(observable);
                        }
                    }
                    File folder = new File(this.getFilesDir().getPath() + "/SyncReceive");
                    if (!folder.exists()) {
                        folder.mkdir();
                    }
                    if (dataObservable != null) {
                        dataObservable.observeOn(AndroidSchedulers.mainThread()).subscribe(
                                bytes -> {
                                    if (mActivity.get() == null) {
                                        //Save data to cache
                                        return;
                                    }
                                    service.receiveTransaction(bytes, new SynchronizationService.SynchronizationInterface() {
                                        @Override
                                        public void onAddTransaction(TransactionModel model) {
                                            MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(mActivity.get());
                                            Transaction transaction = TransactionModel.toTransaction(model, mActivity.get());
                                            transaction.setId((int)db.getTransactionDao().add(transaction));
                                            if (model.Position != null) {
                                                TransactionLocation location = LocationModel.toTransactionLocation(model.Position);
                                                location.setTransactionId(transaction.getId());
                                                db.getTransactionDao().add(location);
                                            }
                                            updateAccountBalance(db.getAccountDao(), transaction.getAccountId(), transaction.getAmount());
                                            if (model.OtherTransaction != null) {
                                                Transaction otherTransaction = TransactionModel.toTransaction(model.OtherTransaction, mActivity.get());
                                                otherTransaction.setOtherTransactionId(transaction.getId());
                                                otherTransaction.setId((int)db.getTransactionDao().add(otherTransaction));
                                                transaction.setOtherTransactionId(otherTransaction.getId());
                                                db.getTransactionDao().update(transaction);
                                                if (model.OtherTransaction.Position != null) {
                                                    TransactionLocation location = LocationModel.toTransactionLocation(model.OtherTransaction.Position);
                                                    location.setTransactionId(otherTransaction.getId());
                                                    db.getTransactionDao().add(location);
                                                }
                                                updateAccountBalance(db.getAccountDao(), otherTransaction.getAccountId(), otherTransaction.getAmount());
                                            }
                                        }

                                        @Override
                                        public void onEditTransaction(TransactionModel oldModel, TransactionModel newModel) {

                                        }

                                        @Override
                                        public void onRemoveTransaction(TransactionModel model) {

                                        }
                                    });
                                },
                                exception -> {
                                },
                                this::querySynchronization
                        );
                    } else {
                        querySynchronization();
                    }
                }
        );
    }

}
