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
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Menu;
import android.view.MenuItem;

import java.io.File;
import java.lang.ref.WeakReference;
import java.math.BigDecimal;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import io.reactivex.android.schedulers.AndroidSchedulers;
import ru.alexeystarchikov.moneywallet.Cloud.Models.LocationModel;
import ru.alexeystarchikov.moneywallet.Cloud.Models.SplitModel;
import ru.alexeystarchikov.moneywallet.Cloud.Models.TransactionModel;
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;
import ru.alexeystarchikov.moneywallet.Dao.AccountDao;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.Split;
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
                    querySynchronizationToReceive();
                    querySynchronizationToSend();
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
        mWrapper = new WeakReference<OneDriveClientWrapper>(OneDriveClientWrapper.getInstance(this));
        new Handler().postDelayed(this::querySynchronizationToReceive, 3000);
        new Handler().postDelayed(this::querySynchronizationToSend, 3000);
    }

    private void querySynchronizationToReceive() {
        if (PreferenceManager.getDefaultSharedPreferences(this).getBoolean("sync_enabled", false)) {
            Handler handler = new Handler();
            handler.postDelayed(this::processSynchronizationReceive, 30 * 1000);
        }
    }

    private void querySynchronizationToSend() {
        if (PreferenceManager.getDefaultSharedPreferences(this).getBoolean("sync_enabled", false)) {
            Handler handler = new Handler();
            handler.postDelayed(this::processSynchronizationSend, 30 * 1000);
        }
    }

    private WeakReference<MainActivity> mActivity;
    private WeakReference<OneDriveClientWrapper> mWrapper;

    private void updateAccountBalance(AccountDao dao, int accountId, BigDecimal amount) {
        Account account = dao.get(accountId);
        updateAccountBalance(dao, account, amount);
    }

    private void updateAccountBalance(AccountDao dao, Account account, BigDecimal amount) {
        if (account.getBalance() == null) {
            account.setBalance(BigDecimal.valueOf(dao.getBalance(account.getId())));
        }
        account.setBalance(account.getBalance().add(amount));
        dao.update(account);
    }

    private Transaction findTransaction(MoneyWalletDatabase db, TransactionModel model) {
        return db.getTransactionDao().find(
                model.Date,
                Double.parseDouble(model.Amount),
                model.Account,
                model.Receiver,
                model.Category,
                model.Project
        );
    }

    private void processSynchronizationReceive() {
        if (mActivity.get() == null || mWrapper.get() == null)
            return;
        if (!mWrapper.get().isSyncEnabled()) {
            return;
        }
        if (!mWrapper.get().isNetworkEnabled() && mWrapper.get().isSyncEnabled()) {
            querySynchronizationToReceive();
            return;
        }
        mWrapper.get().init().subscribe(
                initialized -> {
                    if (mActivity.get() == null || mWrapper.get() == null)
                        return;
                    String deviceName = PreferenceManager.getDefaultSharedPreferences(this).getString("sync_device_name", "");
                    if (!TextUtils.isEmpty(deviceName) && initialized) {
                        SynchronizationService service = SynchronizationService.getInstance(mActivity.get());
                        File folder = new File(this.getFilesDir().getPath() + "/SyncReceive");
                        if (!folder.exists()) {
                            folder.mkdir();
                        }
                        mWrapper.get().getTransactions(deviceName).observeOn(AndroidSchedulers.mainThread()).subscribe(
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
                                            if (transaction == null)
                                                return;
                                            transaction.setId((int) db.getTransactionDao().add(transaction));
                                            if (model.Position != null) {
                                                TransactionLocation location = LocationModel.toTransactionLocation(model.Position);
                                                location.setTransactionId(transaction.getId());
                                                db.getTransactionDao().add(location);
                                            }
                                            updateAccountBalance(db.getAccountDao(), transaction.getAccountId(), transaction.getAmount());
                                            if (model.OtherTransaction != null) {
                                                Transaction otherTransaction = TransactionModel.toTransaction(model.OtherTransaction, mActivity.get());
                                                otherTransaction.setOtherTransactionId(transaction.getId());
                                                otherTransaction.setId((int) db.getTransactionDao().add(otherTransaction));
                                                transaction.setOtherTransactionId(otherTransaction.getId());
                                                db.getTransactionDao().update(transaction);
                                                if (model.OtherTransaction.Position != null) {
                                                    TransactionLocation location = LocationModel.toTransactionLocation(model.OtherTransaction.Position);
                                                    location.setTransactionId(otherTransaction.getId());
                                                    db.getTransactionDao().add(location);
                                                }
                                                updateAccountBalance(db.getAccountDao(), otherTransaction.getAccountId(), otherTransaction.getAmount());
                                            }
                                            if (model.Splits != null && model.Splits.size() > 0) {
                                                for (SplitModel splitModel : model.Splits) {
                                                    Split split = SplitModel.toSplit(splitModel, mActivity.get());
                                                    split.setTransactionId(transaction.getId());
                                                    db.getTransactionDao().add(split);
                                                }
                                            }
                                        }

                                        @Override
                                        public void onEditTransaction(TransactionModel oldModel, TransactionModel newModel) {
                                            MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(mActivity.get());
                                            if (db.getAccountDao().find(oldModel.Account) == null || db.getAccountDao().find(newModel.Account) == null)
                                                return;
                                            Transaction oldTransaction = db.getTransactionDao().find(
                                                    oldModel.Date,
                                                    Double.parseDouble(oldModel.Amount),
                                                    oldModel.Account,
                                                    oldModel.Receiver,
                                                    oldModel.Category,
                                                    oldModel.Project
                                            );
                                            updateAccountBalance(db.getAccountDao(), oldTransaction.getAccountId(), oldTransaction.getAmount().negate());
                                            oldTransaction.setDate(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).parse(newModel.Date, new ParsePosition(0)));
                                            oldTransaction.setAccountId(db.getAccountDao().find(newModel.Account).getId());
                                            if (!TextUtils.isEmpty(newModel.Receiver)) {
                                                Receiver receiver = db.getReceiverDao().find(newModel.Receiver);
                                                if (receiver == null) {
                                                    receiver = new Receiver();
                                                    receiver.setName(newModel.Receiver);
                                                    receiver.setId((int) db.getReceiverDao().add(receiver));
                                                }
                                                oldTransaction.setReceiverId(receiver.getId());
                                            }
                                            oldTransaction.setAmount(BigDecimal.valueOf(Double.parseDouble(newModel.Amount)));
                                            updateAccountBalance(db.getAccountDao(), oldTransaction.getAccountId(), oldTransaction.getAmount());
                                            oldTransaction.setMemo(newModel.Memo);
                                            oldTransaction.setNumber(newModel.Number);
                                            oldTransaction.setConfirmed(newModel.IsConfirmed);
                                            oldTransaction.setContact(newModel.Contact);
                                            if (!TextUtils.isEmpty(newModel.Project)) {
                                                String[] parts = newModel.Project.split(":");
                                                Integer parentId = null;
                                                ru.alexeystarchikov.moneywallet.Models.Project project = null;
                                                for (int i = 0; i < parts.length; ++i) {
                                                    project = parentId != null ? db.getProjectDao().find(parts[i], parentId) : db.getProjectDao().find(parts[i]);
                                                    if (project == null) {
                                                        project = new Project(parts[i], null);
                                                        project.setParentId(parentId);
                                                        StringBuilder name = new StringBuilder(parts[0]);
                                                        for (int j = 1; j < i; ++j) {
                                                            name.append(":").append(parts[j]);
                                                        }
                                                        if (i > 0) {
                                                            name.append(":").append(parts[i]);
                                                        }
                                                        project.setFullName(name.toString());
                                                        parentId = (int) db.getProjectDao().add(project);
                                                    }
                                                    else
                                                    {
                                                        parentId = project.getId();
                                                    }
                                                }
                                                oldTransaction.setProjectId(parentId);
                                            }
                                            if (!TextUtils.isEmpty(newModel.Category)) {
                                                String[] parts = newModel.Category.split(":");
                                                Integer parentId = null;
                                                ru.alexeystarchikov.moneywallet.Models.Category category = null;
                                                for (int i = 0; i < parts.length; ++i) {
                                                    category = parentId != null ? db.getCategoryDao().find(parts[i], parentId) : db.getCategoryDao().find(parts[i]);
                                                    if (category == null) {
                                                        category = new Category(parts[i], oldTransaction.getAmount().compareTo(BigDecimal.ZERO) > 0);
                                                        category.setParentId(parentId);
                                                        StringBuilder name = new StringBuilder(parts[0]);
                                                        for (int j = 1; j < i; ++j) {
                                                            name.append(":").append(parts[j]);
                                                        }
                                                        if (i > 0) {
                                                            name.append(":").append(parts[i]);
                                                        }
                                                        category.setFullName(name.toString());
                                                        parentId = (int) db.getCategoryDao().add(category);
                                                    }
                                                    else
                                                    {
                                                        parentId = category.getId();
                                                    }
                                                }
                                                oldTransaction.setCategoryId(parentId);
                                            } else if (newModel.OtherTransaction != null) {
                                                //process transfer
                                                Transaction otherTransaction = TransactionModel.toTransaction(newModel.OtherTransaction, mActivity.get());
                                                updateAccountBalance(db.getAccountDao(), otherTransaction.getAccountId(), otherTransaction.getAmount().negate());
                                                if (oldModel.OtherTransaction == null) {
                                                    //Create transfer
                                                    db.getTransactionDao().removeSplits(oldTransaction.getId());
                                                    otherTransaction.setOtherTransactionId(oldTransaction.getId());
                                                    int id = (int)db.getTransactionDao().add(otherTransaction);
                                                    otherTransaction.setId(id);
                                                    oldTransaction.setOtherTransactionId(id);
                                                } else {
                                                    Transaction oldOtherTransaction = findTransaction(db, oldModel);
                                                    updateAccountBalance(db.getAccountDao(), oldOtherTransaction.getAccountId(), oldOtherTransaction.getAmount().negate());
                                                    otherTransaction.setId(oldOtherTransaction.getId());
                                                    db.getTransactionDao().update(otherTransaction);
                                                }
                                            } else if (oldModel.OtherTransaction != null) {
                                                //Have to remove paired transaction from transfer
                                                Transaction oldOtherTransaction = db.getTransactionDao().get(oldTransaction.getOtherTransactionId());
                                                updateAccountBalance(db.getAccountDao(), oldOtherTransaction.getAccountId(), oldOtherTransaction.getAmount().negate());
                                                db.getTransactionDao().removeLocation(oldTransaction.getOtherTransactionId());
                                                db.getTransactionDao().removeSplits(oldTransaction.getOtherTransactionId());
                                                db.getTransactionDao().removeTransaction(oldTransaction.getOtherTransactionId());
                                                oldTransaction.setOtherTransactionId(null);
                                            }
                                            db.getTransactionDao().update(oldTransaction);
                                            updateAccountBalance(db.getAccountDao(), db.getAccountDao().find(oldModel.Account), BigDecimal.valueOf(Double.parseDouble(oldModel.Amount)).negate());
                                            if (oldModel.OtherTransaction != null) {
                                                updateAccountBalance(db.getAccountDao(), db.getAccountDao().find(oldModel.OtherTransaction.Account), BigDecimal.valueOf(Double.parseDouble(oldModel.OtherTransaction.Amount)).negate());
                                            }
                                            updateAccountBalance(db.getAccountDao(), db.getAccountDao().find(newModel.Account), BigDecimal.valueOf(Double.parseDouble(newModel.Amount)));
                                            if (newModel.OtherTransaction != null) {
                                                updateAccountBalance(db.getAccountDao(), db.getAccountDao().find(newModel.OtherTransaction.Account), BigDecimal.valueOf(Double.parseDouble(oldModel.OtherTransaction.Amount)));
                                            }
                                            //Splits
                                            if (oldModel.Splits != null || newModel.Splits != null) {
                                                List<Split> oldSplits = new ArrayList<>();
                                                if (oldModel.Splits != null) {
                                                    for (SplitModel splitModel : oldModel.Splits) {
                                                        oldSplits.add(SplitModel.toSplit(splitModel, mActivity.get()));
                                                    }
                                                }
                                                List<Split> newSplits = new ArrayList<>();
                                                if (newModel.Splits != null) {
                                                    for (SplitModel splitModel : newModel.Splits) {
                                                        newSplits.add(SplitModel.toSplit(splitModel, mActivity.get()));
                                                    }
                                                }
                                                //Removed/Edited splits
                                                int i = 0;
                                                while (i < oldSplits.size()) {
                                                    Split split = null;
                                                    for (int j = 0; j < newSplits.size(); ++j) {
                                                        if (newSplits.get(j).getId() == oldSplits.get(i).getId()) {
                                                            split = newSplits.get(j);
                                                            break;
                                                        }
                                                    }
                                                    List<Split> presentSplits = db.getTransactionDao().getSplits(oldTransaction.getId());
                                                    Split currentSplit = null;
                                                    for (int j = 0; j < presentSplits.size(); ++j) {
                                                        Split ps = presentSplits.get(j);

                                                        if (ps.getAmount().compareTo(oldSplits.get(i).getAmount()) == 0 &&
                                                                (ps.getCategoryId() == oldSplits.get(i).getCategoryId() || (ps.getCategoryId() != null && ps.getCategoryId().equals(oldSplits.get(i).getCategoryId()))) &&
                                                                (ps.getProjectId() == oldSplits.get(i).getProjectId() || (ps.getProjectId() != null && ps.getProjectId().equals(oldSplits.get(i).getProjectId()))) &&
                                                                (ps.getMemo() == oldSplits.get(i).getMemo() || (ps.getMemo() != null && ps.getMemo().equals(oldSplits.get(i).getMemo())))) {
                                                            currentSplit = ps;
                                                            break;
                                                        }
                                                    }
                                                    if (split == null) {
                                                        //Removed split
                                                        if (currentSplit != null) {
                                                            db.getTransactionDao().remove(currentSplit);
                                                            presentSplits.remove(currentSplit);
                                                            oldSplits.remove(i);
                                                        } else {
                                                            ++i;
                                                        }
                                                    } else if (currentSplit != null) {
                                                        //Edited split
                                                        currentSplit.setAmount(split.getAmount());
                                                        currentSplit.setCategoryId(split.getCategoryId());
                                                        currentSplit.setProjectId(split.getProjectId());
                                                        currentSplit.setMemo(split.getMemo());
                                                        db.getTransactionDao().update(currentSplit);
                                                        oldSplits.remove(i);
                                                    } else {
                                                        ++i;
                                                    }
                                                }
                                                //Added splits
                                                for (Split split : newSplits) {
                                                    split.setTransactionId(oldTransaction.getId());
                                                    db.getTransactionDao().add(split);
                                                }
                                            }
                                            //Location
                                            TransactionLocation oldLocation = db.getTransactionDao().getLocation(oldTransaction.getId());
                                            TransactionLocation newLocation = null;
                                            if (newModel.Position != null) {
                                                newLocation = LocationModel.toTransactionLocation(newModel.Position);
                                            }
                                            if (oldLocation != null) {
                                                if (newLocation == null) {
                                                    db.getTransactionDao().remove(oldLocation);
                                                } else {
                                                    oldLocation.assignData(newLocation);
                                                    db.getTransactionDao().update(oldLocation);
                                                }
                                            } else if (newLocation != null) {
                                                newLocation.setTransactionId(oldTransaction.getId());
                                                db.getTransactionDao().add(newLocation);
                                            }
                                        }

                                        @Override
                                        public void onRemoveTransaction(TransactionModel model) {
                                            MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(mActivity.get());
                                            if (db.getAccountDao().find(model.Account) == null)
                                                return;
                                            if (model.OtherTransaction != null &&
                                                    db.getAccountDao().find(model.OtherTransaction.Account) == null)
                                                return;
                                            Transaction transaction = db.getTransactionDao().find(
                                                    model.Date,
                                                    Double.parseDouble(model.Amount),
                                                    model.Account,
                                                    model.Receiver,
                                                    model.Category,
                                                    model.Project
                                            );
                                            if (transaction != null) {
                                                updateAccountBalance(db.getAccountDao(), transaction.getAccountId(), transaction.getAmount().negate());
                                                db.getTransactionDao().removeLocation(transaction.getId());
                                                db.getTransactionDao().removeSplits(transaction.getId());
                                                db.getTransactionDao().remove(transaction);
                                            }
                                            if (model.OtherTransaction != null) {
                                                transaction = db.getTransactionDao().find(
                                                        model.OtherTransaction.Date,
                                                        Double.parseDouble(model.OtherTransaction.Amount),
                                                        model.OtherTransaction.Account,
                                                        model.OtherTransaction.Receiver,
                                                        model.OtherTransaction.Category,
                                                        model.OtherTransaction.Project
                                                );
                                                if (transaction != null) {
                                                    updateAccountBalance(db.getAccountDao(), transaction.getAccountId(), transaction.getAmount().negate());
                                                    db.getTransactionDao().removeLocation(transaction.getId());
                                                    db.getTransactionDao().removeSplits(transaction.getId());
                                                    db.getTransactionDao().remove(transaction);
                                                }
                                            }
                                        }
                                    });
                                },
                                exception -> {
                                    querySynchronizationToReceive();
                                },
                                this::querySynchronizationToReceive
                        );
                    } else {
                        querySynchronizationToReceive();
                    }
                }
        );
    }

    private void processSynchronizationSend() {
        if (mActivity.get() == null || mWrapper.get() == null)
            return;
        if (!mWrapper.get().isSyncEnabled()) {
            return;
        }
        if (!mWrapper.get().isNetworkEnabled() && mWrapper.get().isSyncEnabled()) {
            querySynchronizationToSend();
            return;
        }
        mWrapper.get().init().subscribe(
                initialized -> {
                    if (mActivity.get() == null || mWrapper.get() == null)
                        return;
                    if (initialized) {
                        SynchronizationService service = SynchronizationService.getInstance(mActivity.get());
                        service.sendCache();
                    } else {
                        querySynchronizationToSend();
                    }
                }
        );
    }

}
