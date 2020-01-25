package ru.alexeystarchikov.moneywallet;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import org.greenrobot.eventbus.EventBus;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

import javax.inject.Inject;

import io.reactivex.Single;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dialogs.LocationSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.HistoryScheduledSplit;
import ru.alexeystarchikov.moneywallet.Models.HistoryScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.LocationSourceEnum;
import ru.alexeystarchikov.moneywallet.Models.ScheduleEditHistory;
import ru.alexeystarchikov.moneywallet.Models.ScheduledSplit;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;
import ru.alexeystarchikov.moneywallet.Services.HistoryScheduledTransactionFactory;
import ru.alexeystarchikov.moneywallet.Services.Notifications.ModelFactory;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotificationPair;
import ru.alexeystarchikov.moneywallet.Services.ScheduledTransactionFactory;
import ru.alexeystarchikov.moneywallet.helpers.LocationObserver;
import ru.alexeystarchikov.moneywallet.helpers.ReceiptInfo;
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper;

public class TransactionFragment extends Fragment {

    static final String ARG_TRANSACTION_ID = TransactionFragment.class.getName() + ".TRANSACTION_ID";
    static final String ARG_SCHEDULE_FLAG = TransactionFragment.class.getName() + ".SCHEDULE_FLAG";
    static final String ARG_DUPLICATE = TransactionFragment.class.getName() + ".DUPLICATE";
    static final String ARG_DATE = TransactionFragment.class.getName() + ".DATE";
    static final String ARG_AMOUNT = TransactionFragment.class.getName() + ".AMOUNT";
    static final String ARG_ACCOUNT_ID = TransactionFragment.class.getName() + ".ACCOUNT_ID";
    static final String ARG_RECEIPT_INFO = TransactionFragment.class.getName() + ".RECEIPT_INFO";
    static final String ARG_EDIT_AND_EXECUTE = TransactionFragment.class.getName() + ".EDIT_AND_EXECUTE";

    public static TransactionFragment newInstance(int transactionId, boolean isScheduled, boolean duplicate, Integer accountId, boolean execute) {
        TransactionFragment fragment = new TransactionFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_TRANSACTION_ID, transactionId);
        args.putBoolean(ARG_SCHEDULE_FLAG, isScheduled);
        args.putBoolean(ARG_DUPLICATE, duplicate);
        if (accountId != null) {
            args.putInt(ARG_ACCOUNT_ID, accountId);
        }
        args.putBoolean(ARG_EDIT_AND_EXECUTE, execute);
        fragment.setArguments(args);
        return fragment;
    }

    public static TransactionFragment newInstance(Date date, BigDecimal amount, String receiptInfo) {
        TransactionFragment fragment = new TransactionFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_DATE, date);
        args.putSerializable(ARG_AMOUNT, amount);
        if (!StringUtils.isEmpty(receiptInfo)) {
            args.putString(ARG_RECEIPT_INFO, receiptInfo);
        }
        fragment.setArguments(args);
        return fragment;
    }

    public TransactionFragment() {

    }

    @Inject
    MoneyWalletDatabase mDatabase;

    private static final String FIELD_TRANSACTION_ID = "TRANSACTION_ID";
    private static final String FIELD_DUPLICATE = "DUPLICATE";
    private static final String FIELD_SCHEDULE_MODE = "SCHEDULE_MODE";
    private static final String FIELD_POSITION = "POSITION";
    private static final String FIELD_TRANSACTION_LOCATION_LAT = "TRANSACTION_LOCATION_LAT";
    private static final String FIELD_TRANSACTION_LOCATION_LON = "TRANSACTION_LOCATION_LON";
    private static final String FIELD_USE_LOCATION = "USE_LOCATION_BY_DEFAULT";
    private static final String FIELD_HAS_CHANGED = "HAS_CHANGED";
    private static final String FIELD_EDIT_AND_EXECUTE = "EDIT_AND_EXECUTE";

    private int mTransactionId;
    private boolean mDuplicate;
    private boolean mScheduleMode;
    private boolean mEditAndExecute = false;
    private TransactionLocation mTransactionLocation;
    private Location mPosition;
    private LocationObserver mLocationObserver;
    private Menu mOptionsMenu;
    private boolean useLocationByDefault;
    private boolean hasChanged;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }

        mTransactionId = 0;
        if (getArguments() != null) {
            mTransactionId = getArguments().getInt(ARG_TRANSACTION_ID, 0);
            mDuplicate = getArguments().getBoolean(ARG_DUPLICATE, false);
            mScheduleMode = getArguments().getBoolean(ARG_SCHEDULE_FLAG, false);
            mEditAndExecute = getArguments().getBoolean(ARG_EDIT_AND_EXECUTE, false);

            if (mTransactionId > 0 && !mDuplicate && !mEditAndExecute) {
                getActivity().setTitle(R.string.transaction_edit_title);
            } else {
                getActivity().setTitle(R.string.transaction_create_title);
            }
        }
        if (mTransactionId > 0 && !mScheduleMode && !mDuplicate) {
            mTransactionLocation = mDatabase.getTransactionDao().getLocation(mTransactionId);
            if (mTransactionLocation != null && mDuplicate) {
                mTransactionLocation.setId(0);
                mTransactionLocation.setTransactionId(0);
            }
        }
        useLocationByDefault = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean("default_location_usage", true);

        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey(FIELD_TRANSACTION_ID)) {
                mTransactionId = savedInstanceState.getInt(FIELD_TRANSACTION_ID);
            }
            if (savedInstanceState.containsKey(FIELD_DUPLICATE)) {
                mDuplicate = savedInstanceState.getBoolean(FIELD_DUPLICATE);
            }
            if (savedInstanceState.containsKey(FIELD_SCHEDULE_MODE)) {
                mScheduleMode = savedInstanceState.getBoolean(FIELD_SCHEDULE_MODE);
            }
            if (savedInstanceState.containsKey(FIELD_EDIT_AND_EXECUTE)) {
                mEditAndExecute = savedInstanceState.getBoolean(FIELD_EDIT_AND_EXECUTE);
            }
            if (savedInstanceState.containsKey(FIELD_POSITION)) {
                mPosition = savedInstanceState.getParcelable(FIELD_POSITION);
            }
            if (savedInstanceState.containsKey(FIELD_TRANSACTION_LOCATION_LAT) &&
                    savedInstanceState.containsKey(FIELD_TRANSACTION_LOCATION_LON)) {
                mTransactionLocation = new TransactionLocation();
                mTransactionLocation.setLatitude(savedInstanceState.getDouble(FIELD_TRANSACTION_LOCATION_LAT));
                mTransactionLocation.setLongitude(savedInstanceState.getDouble(FIELD_TRANSACTION_LOCATION_LON));
                mTransactionLocation.setLocationSource(LocationSourceEnum.Manual);
            }
            useLocationByDefault = savedInstanceState.getBoolean(FIELD_USE_LOCATION, true);
            hasChanged = savedInstanceState.getBoolean(FIELD_HAS_CHANGED, false);
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if (((!mScheduleMode && (mTransactionId == 0 || mDuplicate)) || mEditAndExecute) && useLocationByDefault) {
            lookupForLocation();
        }
    }

    @Override
    public void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    private static final int LOCATION_PERMISSION_REQUEST = 1;

    private void lookupForLocation() {
        Context context = getContext();
        if (context != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
            List<String> permissions = new ArrayList<>();
            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
                permissions.add(Manifest.permission.ACCESS_FINE_LOCATION);
            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)
                permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION);
            if (!preferences.getBoolean("asked_for_location_permissions", false) && !permissions.isEmpty()) {
                preferences.edit().putBoolean("asked_for_location_permissions", true).apply();
                requestPermissions(permissions.toArray(new String[0]), LOCATION_PERMISSION_REQUEST);
                return;
            }
            if (permissions.isEmpty()) {
                if (mLocationObserver == null) {
                    mLocationObserver = new LocationObserver(context, null);
                }
                mLocationObserver.observe(this, mLocationObserverOwner);
            }
        }
    }

    private void stopLocation() {
        if (mLocationObserver != null) {
            mLocationObserver.removeObserver(mLocationObserverOwner);
        }
    }

    private Observer<Location> mLocationObserverOwner = new Observer<Location>() {
        @Override
        public void onChanged(@Nullable Location location) {
            mPosition = location;
        }
    };

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        if (mTransactionId > 0) {
            outState.putInt(FIELD_TRANSACTION_ID, mTransactionId);
        }
        outState.putBoolean(FIELD_DUPLICATE, mDuplicate);
        outState.putBoolean(FIELD_SCHEDULE_MODE, mScheduleMode);
        if (mEditAndExecute) {
            outState.putBoolean(FIELD_EDIT_AND_EXECUTE, true);
        }
        if (mPosition != null) {
            outState.putParcelable(FIELD_POSITION, mPosition);
        }
        if (mTransactionLocation != null && mTransactionLocation.getId() == 0) {
            outState.putDouble(FIELD_TRANSACTION_LOCATION_LAT, mTransactionLocation.getLatitude());
            outState.putDouble(FIELD_TRANSACTION_LOCATION_LON, mTransactionLocation.getLongitude());
        }
        outState.putBoolean(FIELD_USE_LOCATION, useLocationByDefault);
        outState.putBoolean(FIELD_HAS_CHANGED, hasChanged);
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_transaction, menu);
        menu.findItem(R.id.menu_transaction_location).setVisible((!mScheduleMode || mEditAndExecute) && useLocationByDefault);
        menu.findItem(R.id.menu_transaction_remove_location).setVisible(mTransactionLocation != null);
        mOptionsMenu = menu;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                if (this.onBackPressed() && getActivity() != null) {
                    getActivity().onBackPressed();
                }
                return true;
            case R.id.menu_transaction_location:
                if (getActivity() != null) {
                    LocationSelectionDialogFragment dialog;
                    if (mTransactionLocation != null) {
                        dialog = LocationSelectionDialogFragment.newInstance(mTransactionLocation.getLatitude(), mTransactionLocation.getLongitude());
                    } else if (mPosition != null) {
                        dialog = LocationSelectionDialogFragment.newInstance(mPosition.getLatitude(), mPosition.getLongitude());
                    } else {
                        dialog = LocationSelectionDialogFragment.newInstance();
                    }
                    dialog.setOnLocationSelectionDialogListener((lat, lon) -> {
                        if (mTransactionLocation == null) {
                            mTransactionLocation = new TransactionLocation();
                        }
                        mTransactionLocation.setLatitude(lat);
                        mTransactionLocation.setLongitude(lon);
                        mTransactionLocation.setLocationSource(LocationSourceEnum.Manual);
                        mOptionsMenu.findItem(R.id.menu_transaction_remove_location).setVisible(mTransactionLocation != null);
                    });
                    dialog.show(getActivity().getSupportFragmentManager(), "LocationSelectionDialog");
                }
                break;
            case R.id.menu_transaction_remove_location:
                if (getActivity() != null) {
                    new AlertDialog.Builder(getActivity())
                            .setTitle(R.string.transaction_remove_location)
                            .setMessage(R.string.transaction_remove_location_message)
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .setPositiveButton(R.string.transaction_remove_location, (di, what) -> {
                                mTransactionLocation = null;
                                hasChanged = true;
                                mOptionsMenu.findItem(R.id.menu_transaction_remove_location).setVisible(mTransactionLocation != null);
                            })
                            .create()
                            .show();
                }
                break;
            case R.id.menu_transaction_scan_qr:
                ScannerHelper.startScanActivity(this);
                break;
        }
        return super.onOptionsItemSelected(item);
    }

    public boolean onBackPressed() {
        if (hasChanged) {
            if (getActivity() != null) {
                new AlertDialog.Builder(getActivity())
                        .setTitle(R.string.transaction_editor_has_changed)
                        .setMessage(R.string.transaction_editor_cancel_changes)
                        .setPositiveButton(R.string.transaction_editor_confirm_cancel,
                                (dialogInterface, what) -> getActivity().onBackPressed())
                        .setNegativeButton(R.string.dialog_no, null)
                        .show();
                return false;
            }
        }
        return true;
    }

    private ViewPager2 mViewPager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);

        View view = inflater.inflate(R.layout.fragment_transaction, container, false);

        Toolbar toolbar = view.findViewById(R.id.toolbar);
        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity != null) {
            activity.setSupportActionBar(toolbar);
            if (activity.getSupportActionBar() != null) {
                activity.getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            }
        }

        mViewPager = view.findViewById(R.id.viewpager);
        setupViewPager(mViewPager);

        TabLayout tabLayout = view.findViewById(R.id.tabs);
//        tabLayout.setupWithViewPager(mViewPager);

        new TabLayoutMediator(tabLayout, mViewPager,
                (tab, position) -> tab.setText(((ViewPagerAdapter) Objects.requireNonNull(mViewPager.getAdapter())).mFragmentTitleList.get(position))
        ).attach();

        view.findViewById(R.id.transaction_edit_save).setOnClickListener(v -> saveTransaction());

        return view;
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        if (requestCode == ScannerHelper.SCAN_QR_CODE_REQUEST && resultCode == Activity.RESULT_OK && data != null) {
            String format = data.getStringExtra("SCAN_RESULT_FORMAT");
            if (!StringUtils.isEmpty(format) && format.toUpperCase().compareTo("QR_CODE") == 0) {
                String contents = data.getStringExtra("SCAN_RESULT").trim().replace("\u0000", "");
                ReceiptInfo info = ScannerHelper.parseReceipt(contents);
                if (info != null) {
                    for (Fragment fragment : ((ViewPagerAdapter) Objects.requireNonNull(mViewPager.getAdapter())).getFragments()) {
                        if (fragment instanceof TransactionScan) {
                            ((TransactionScan) fragment).scan(info);
                        }
                    }
                }
            }
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    private void saveTransaction() {
        if (getContext() == null || getActivity() == null || mViewPager == null || mViewPager.getAdapter() == null)
            return;

        //checking canSave
        for (Fragment fragment : ((ViewPagerAdapter) mViewPager.getAdapter()).getFragments()) {
            if (!((TransactionFragmentBase) fragment).canSave()) {
                return;
            }
        }

        //fragments processing
        Single<Boolean> queue = null;
        for (Fragment fragment : ((ViewPagerAdapter) mViewPager.getAdapter()).getFragments()) {
            if (fragment instanceof TransactionPrepare) {
                queue = ((TransactionPrepare) fragment).prepare();
            }
        }
        if (queue != null) {
            mCompositeDisposable.add(queue.filter(o -> o).subscribe(o -> processTransactionSave()));
        } else {
            processTransactionSave();
        }
    }

    private void processTransactionSave() {
        if (getContext() == null || getActivity() == null || mViewPager == null || mViewPager.getAdapter() == null)
            return;

        Transaction oldTransaction = mTransactionId > 0 && !mDuplicate && !mEditAndExecute ?
                mDatabase.getTransactionDao().get(mTransactionId) :
                null;
        TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, oldTransaction);

        int transactionId = 0;
        boolean useLocation = !mScheduleMode || mEditAndExecute;
        for (Fragment fragment : ((ViewPagerAdapter) mViewPager.getAdapter()).getFragments()) {
            transactionId = ((TransactionFragmentBase) fragment).saveTransaction(transactionId);
            if (transactionId < 0)
                return;
            if (fragment instanceof TransactionUseLocation) {
                useLocation = ((TransactionUseLocation) fragment).useLocation();
            }
        }

        if (!mScheduleMode || mEditAndExecute) {
            Transaction transaction = mDatabase.getTransactionDao().get(transactionId);
            //updating location
            if (mTransactionLocation != null) {
                if (mTransactionLocation.getId() > 0) {
                    //updating existing location
                    mDatabase.getTransactionDao().update(mTransactionLocation);
                    if (transaction.getOtherTransactionId() != null) {
                        TransactionLocation location = mDatabase.getTransactionDao().getLocation(transaction.getId());
                        TransactionLocation otherLocation = mDatabase.getTransactionDao().getLocation(transaction.getOtherTransactionId());
                        if (otherLocation != null) {
                            location.setId(otherLocation.getId());
                            location.setTransactionId(otherLocation.getTransactionId());
                            mDatabase.getTransactionDao().update(location);
                        } else {
                            location.setId(0);
                            location.setTransactionId(transaction.getOtherTransactionId());
                            mDatabase.getTransactionDao().add(location);
                        }
                    }
                } else {
                    //there was no location before
                    mTransactionLocation.setTransactionId(transactionId);
                    mDatabase.getTransactionDao().add(mTransactionLocation);
                    if (transaction.getOtherTransactionId() != null) {
                        TransactionLocation otherLocation = mDatabase.getTransactionDao().getLocation(transactionId);
                        otherLocation.setId(0);
                        otherLocation.setTransactionId(transaction.getOtherTransactionId());
                        mDatabase.getTransactionDao().add(otherLocation);
                    }
                }
            } else if (useLocation && mPosition != null) {
                mTransactionLocation = new TransactionLocation();
                mTransactionLocation.setTransactionId(transactionId);
                mTransactionLocation.setLatitude(mPosition.getLatitude());
                mTransactionLocation.setLongitude(mPosition.getLongitude());
                mTransactionLocation.setAccuracy(mPosition.getAccuracy());
                if (mPosition.hasAltitude()) {
                    mTransactionLocation.setAltitude(mPosition.getAltitude());
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        if (mPosition.hasVerticalAccuracy()) {
                            mTransactionLocation.setAltitudeAccuracy((double) mPosition.getVerticalAccuracyMeters());
                        }
                    }
                }
                if (mPosition.getProvider().equals(LocationManager.GPS_PROVIDER)) {
                    mTransactionLocation.setLocationSource(LocationSourceEnum.Satellite);
                } else if (mPosition.getProvider().equals(LocationManager.NETWORK_PROVIDER)) {
                    mTransactionLocation.setLocationSource(LocationSourceEnum.Cellular);
                }
                mDatabase.getTransactionDao().add(mTransactionLocation);
                if (transaction.getOtherTransactionId() != null) {
                    mTransactionLocation.setTransactionId(transaction.getOtherTransactionId());
                    mDatabase.getTransactionDao().add(mTransactionLocation);
                }
            } else if (mTransactionId > 0 && mDatabase.getTransactionDao().getLocation(mTransactionId) != null) {
                mDatabase.getTransactionDao().removeLocation(mTransactionId);
            }

            TransactionNotification newTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
            EventBus.getDefault().post(new TransactionNotificationPair(oldTransactionNotification, newTransactionNotification));
        }
        if (mScheduleMode) {
            int id = mEditAndExecute
                    ? mTransactionId
                    : transactionId;
            ScheduledTransaction scheduledTransaction = mDatabase.getScheduledTransactionDao().get(id);

            if (mEditAndExecute) {
                ScheduledTransaction otherScheduledTransaction = scheduledTransaction.getOtherTransactionId() != null
                        ? mDatabase.getScheduledTransactionDao().get(scheduledTransaction.getOtherTransactionId())
                        : null;
                ScheduledTransactionListFragment.skipScheduledTransaction(mDatabase, scheduledTransaction, otherScheduledTransaction);
                //Updating history
                List<ScheduledSplit> scheduledSplits = new ArrayList<>();
                for (Split split : mDatabase.getTransactionDao().getSplits(transactionId)) {
                    ScheduledSplit scheduledSplit = new ScheduledSplit();
                    scheduledSplit.setAmount(split.getAmount());
                    scheduledSplit.setCategoryId(split.getCategoryId());
                    scheduledSplit.setProjectId(split.getProjectId());
                    scheduledSplit.setMemo(split.getMemo());
                    scheduledSplit.setTransactionId(mTransactionId);
                }
                ScheduledTransactionListFragment.updateScheduledHistory(mDatabase, scheduledTransaction, otherScheduledTransaction, scheduledSplits, ScheduleEditHistory.Execute);
                if (ScheduledTransactionFactory.isNothingToExecute(scheduledTransaction)) {
                    ScheduledTransactionListFragment.updateScheduledHistory(mDatabase, scheduledTransaction, otherScheduledTransaction, scheduledSplits, ScheduleEditHistory.NothingToExecute);
                }
            } else {
                boolean hasHistory = mDatabase.getHistoryScheduledTransactionDao().hasHistory(id);
                HistoryScheduledTransaction historyScheduledTransaction =
                        HistoryScheduledTransactionFactory.fromScheduledTransaction(
                                scheduledTransaction,
                                !hasHistory ?
                                        ScheduleEditHistory.Create :
                                        ScheduleEditHistory.Edit
                        );
                if (historyScheduledTransaction != null) {
                    int historyId = (int) mDatabase.getHistoryScheduledTransactionDao().add(historyScheduledTransaction);
                    historyScheduledTransaction.setId(historyId);
                    if (scheduledTransaction.getOtherTransactionId() != null) {
                        ScheduledTransaction otherScheduledTransaction = mDatabase.getScheduledTransactionDao().get(scheduledTransaction.getOtherTransactionId());
                        HistoryScheduledTransaction otherHistoryScheduledTransaction =
                                HistoryScheduledTransactionFactory.fromScheduledTransaction(
                                        otherScheduledTransaction,
                                        hasHistory ?
                                                ScheduleEditHistory.Create :
                                                ScheduleEditHistory.Edit
                                );
                        if (otherHistoryScheduledTransaction != null) {
                            otherHistoryScheduledTransaction.setOtherId(historyScheduledTransaction.getId());
                            otherHistoryScheduledTransaction.setId((int) mDatabase.getHistoryScheduledTransactionDao().add(otherHistoryScheduledTransaction));
                            historyScheduledTransaction.setOtherId(otherHistoryScheduledTransaction.getId());
                            mDatabase.getHistoryScheduledTransactionDao().update(historyScheduledTransaction);
                        }
                    } else {
                        List<ScheduledSplit> scheduledSplits = mDatabase.getScheduledTransactionDao().getSplits(id);
                        for (ScheduledSplit scheduledSplit : scheduledSplits) {
                            HistoryScheduledSplit historyScheduledSplit = HistoryScheduledTransactionFactory.fromScheduledSplit(scheduledSplit);
                            historyScheduledSplit.setParentId(historyScheduledTransaction.getId());
                            mDatabase.getHistoryScheduledTransactionDao().add(historyScheduledSplit);
                        }
                    }
                }
            }
        }

        getActivity().onBackPressed();
    }

    private void setupViewPager(ViewPager2 viewPager) {
        ViewPagerAdapter adapter = new ViewPagerAdapter(this);
        TransactionTransactionFragment transactionFragment = null;
        TransactionSplitsFragment splitsFragment = null;
        TransactionRecurringFragment recurringFragment = null;
        List<Fragment> fragments = this.getChildFragmentManager().getFragments();
        if (fragments.isEmpty()) {
            if (getArguments() != null) {
                Bundle arguments = getArguments();
                transactionFragment = TransactionTransactionFragment.newInstance(
                        arguments.getInt(ARG_TRANSACTION_ID, 0),
                        arguments.getBoolean(ARG_SCHEDULE_FLAG, false),
                        arguments.getBoolean(ARG_DUPLICATE, false),
                        (Date) arguments.getSerializable(ARG_DATE),
                        (BigDecimal) arguments.getSerializable(ARG_AMOUNT),
                        arguments.containsKey(ARG_ACCOUNT_ID) ? arguments.getInt(ARG_ACCOUNT_ID) : null,
                        arguments.getBoolean(ARG_EDIT_AND_EXECUTE, false)
                );
                splitsFragment =
                        TransactionSplitsFragment.newInstance(
                                arguments.getInt(ARG_TRANSACTION_ID),
                                arguments.getBoolean(ARG_SCHEDULE_FLAG),
                                arguments.getBoolean(ARG_DUPLICATE),
                                arguments.getString(ARG_RECEIPT_INFO, null),
                                arguments.getBoolean(ARG_EDIT_AND_EXECUTE, false)
                        );
                if (mScheduleMode && !mEditAndExecute) {
                    recurringFragment =
                            TransactionRecurringFragment.newInstance(arguments.getInt(ARG_TRANSACTION_ID));
                }
            }
        } else {
            transactionFragment = (TransactionTransactionFragment) fragments.get(0);
            splitsFragment = (TransactionSplitsFragment) fragments.get(1);
            if (mScheduleMode && !mEditAndExecute && fragments.size() > 2) {
                recurringFragment = (TransactionRecurringFragment) fragments.get(2);
            }
        }
        if (transactionFragment != null) {
            TransactionSplitsFragment finalSplitsFragment = splitsFragment;
            TransactionRecurringFragment finalRecurringFragment = recurringFragment;
            transactionFragment.setTransactionListener(new TransactionTransactionFragment.TransactionListener() {
                @Override
                public void onResetSplits() {
                    if (finalSplitsFragment != null) {
                        finalSplitsFragment.resetSplits();
                    }
                }

                @Override
                public void onAmountChanged(BigDecimal amount) {
                    finalSplitsFragment.setTransactionAmount(amount);
                }

                @Override
                public void onUseLocation(boolean useLocation) {
                    if (mOptionsMenu != null) {
                        mOptionsMenu.findItem(R.id.menu_transaction_location).setVisible(useLocation);
                    }
                    useLocationByDefault = useLocation;
                    if (useLocation) {
                        lookupForLocation();
                    } else {
                        stopLocation();
                    }
                }

                @Override
                public void onDateChanged(Date date) {
                    if (finalRecurringFragment != null) {
                        finalRecurringFragment.updateDate(date);
                    }
                }

                @Override
                public void onSetSplits(List<Split> splits) {
                    finalSplitsFragment.setSplits(splits);
                }

                @Override
                public void onAccountChanged(Account account) {
                    if (finalSplitsFragment != null) {
                        finalSplitsFragment.setAccount(account.getId());
                    }
                }

                @Override
                public void onChanged() {
                    hasChanged = true;
                }
            });
        }

        if (splitsFragment != null) {
            TransactionTransactionFragment finalTransactionFragment = transactionFragment;
            splitsFragment.setTransactionListener(new TransactionSplitsFragment.TransactionListener() {
                @Override
                public void onHasSplits(boolean hasSplits) {
                    if (finalTransactionFragment != null) {
                        finalTransactionFragment.setHasSplits(hasSplits);
                    }
                }

                @Override
                public void onChanged() {
                    hasChanged = true;
                }
            });
        }
        if (transactionFragment != null) {
            adapter.addFragment(
                    transactionFragment,
                    getString(R.string.transaction_text)
            );
        }
        if (splitsFragment != null) {
            adapter.addFragment(
                    splitsFragment,
                    getString(R.string.splits_text)
            );
        }
        if (mScheduleMode && !mEditAndExecute && recurringFragment != null) {
            adapter.addFragment(
                    recurringFragment,
                    getString(R.string.recurring_text)
            );
            recurringFragment.setTransactionListener(() -> hasChanged = true);
        }
        viewPager.setAdapter(adapter);
    }

    private class ViewPagerAdapter extends FragmentStateAdapter {
        private final List<Fragment> mFragmentList = new ArrayList<>();
        private final List<String> mFragmentTitleList = new ArrayList<>();

        ViewPagerAdapter(Fragment fragment) {
            super(fragment);
        }

        @Override
        public int getItemCount() {
            return mFragmentList.size();
        }

        void addFragment(Fragment fragment, String title) {
            mFragmentList.add(fragment);
            mFragmentTitleList.add(title);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            return mFragmentList.get(position);
        }

        List<Fragment> getFragments() {
            return mFragmentList;
        }
    }

}
