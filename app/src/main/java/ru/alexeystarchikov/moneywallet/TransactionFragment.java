package ru.alexeystarchikov.moneywallet;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;
import androidx.lifecycle.Observer;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import com.google.android.material.tabs.TabLayout;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.inject.Inject;

import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.viewpager.widget.ViewPager;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.Single;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dialogs.LocationSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Preferences.LinksHelper;
import ru.alexeystarchikov.moneywallet.Services.ReceiptInfoService;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel;
import ru.alexeystarchikov.moneywallet.ViewModels.ViewModelFactory;
import ru.alexeystarchikov.moneywallet.helpers.LocationObserver;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.ReceiptInfo;
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper;

public class TransactionFragment extends Fragment {

    private static final String ARG_TRANSACTION_ID = TransactionFragment.class.getName() + ".TRANSACTION_ID";
    private static final String ARG_SCHEDULE_FLAG = TransactionFragment.class.getName() + ".SCHEDULE_FLAG";
    private static final String ARG_DUPLICATE = TransactionFragment.class.getName() + ".DUPLICATE";
    public static final String ARG_DATE = TransactionFragment.class.getName() + ".DATE";
    public static final String ARG_AMOUNT = TransactionFragment.class.getName() + ".AMOUNT";
    public static final String ARG_ACCOUNT_ID = TransactionFragment.class.getName() + ".ACCOUNT_ID";
    private static final String ARG_RECEIPT_INFO = TransactionFragment.class.getName() + ".RECEIPT_INFO";
    private static final String ARG_EDIT_AND_EXECUTE = TransactionFragment.class.getName() + ".EDIT_AND_EXECUTE";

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
    @Inject
    ViewModelProvider.Factory mViewModelFactory;

    private LocationObserver mLocationObserver;
    private Menu mOptionsMenu;
    private boolean hasChanged;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();
    private TransactionEditViewModel mViewModel;
    private Unbinder mUnbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FragmentActivity activity = getActivity();
        if (activity != null) {
            ((App) activity.getApplication()).getAppComponent().inject(this);
            if (mViewModelFactory instanceof ViewModelFactory) {
                ((ViewModelFactory) mViewModelFactory).clear();
            }
            mViewModel = new ViewModelProvider(activity, mViewModelFactory).get(TransactionEditViewModel.class);
        }

        if (getArguments() != null && savedInstanceState == null) {
            int transactionId = getArguments().getInt(ARG_TRANSACTION_ID, 0);
            boolean duplicate = getArguments().getBoolean(ARG_DUPLICATE, false);
            boolean scheduleMode = getArguments().getBoolean(ARG_SCHEDULE_FLAG, false);
            boolean editAndExecute = getArguments().getBoolean(ARG_EDIT_AND_EXECUTE, false);
            mViewModel.init(transactionId, duplicate, scheduleMode, editAndExecute, getArguments());
            if (getActivity() != null && getActivity().getIntent() != null && getActivity().getIntent().getExtras() != null) {
                Bundle extras = getActivity().getIntent().getExtras();
                if (extras.containsKey(TransactionActivity.EXTRA_RECEIPT_INFO)) {
                    scanSplits(extras.getString(TransactionActivity.EXTRA_RECEIPT_INFO));
                }
                //Initializing shortcut data
                if (LinksHelper.hasData(extras)) {
                    mViewModel.initFromTransaction(LinksHelper.bundleToTransaction(extras));
                }
            }
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        FragmentActivity activity = getActivity();
        if (savedInstanceState == null && activity != null && activity.getIntent().getDataString() != null
                && activity.getIntent().getDataString().equals("SCAN_QR_CODE")) {
            ScannerHelper.startScanActivity(this);
        }
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
        mViewModel.editMode().observe(getViewLifecycleOwner(), flag -> {
            Activity activity = getActivity();
            if (activity != null) {
                activity.setTitle(flag ? R.string.transaction_edit_title : R.string.transaction_create_title);
            }
        });
        mViewModel.hasChanged().observe(getViewLifecycleOwner(), flag -> hasChanged = flag);
        mViewModel.canTrackLocation().observe(getViewLifecycleOwner(), trackLocation -> {
            if (trackLocation) {
                lookupForLocation();
            } else {
                stopLocation();
            }
        });
//        mViewModel.hasLocation().observe(getViewLifecycleOwner(), flag -> {
//            if (mOptionsMenu != null)
//                mOptionsMenu.findItem(R.id.menu_transaction_remove_location).setVisible(!flag);
//        });
//        mViewModel.canSetLocation().observe(getViewLifecycleOwner(), flag -> {
//            if (mOptionsMenu != null)
//                mOptionsMenu.findItem(R.id.menu_transaction_location).setVisible(flag);
//        });
    }

    @Override
    public void onDestroyView() {
        if (mUnbinder != null) {
            mUnbinder.unbind();
        }
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    private static final int LOCATION_PERMISSION_REQUEST = 1;

    private void lookupForLocation() {
        Activity activity = getActivity();
        if (activity != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(activity);
            List<String> permissions = new ArrayList<>();
            if (ActivityCompat.checkSelfPermission(
                    activity,
                    Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
                permissions.add(Manifest.permission.ACCESS_FINE_LOCATION);
            if (ActivityCompat.checkSelfPermission(
                    activity,
                    Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)
                permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION);
            if (!preferences.getBoolean("asked_for_location_permissions", false) && !permissions.isEmpty()) {
                preferences.edit().putBoolean("asked_for_location_permissions", true).apply();
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION);
                ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_COARSE_LOCATION);
                ActivityCompat.requestPermissions(activity, permissions.toArray(new String[0]), LOCATION_PERMISSION_REQUEST);
                return;
            }
            if (permissions.isEmpty()) {
                if (mLocationObserver == null) {
                    mLocationObserver = new LocationObserver(activity, null);
                } else {
                    mLocationObserver.removeObserver(mLocationObserverOwner);
                }
                mLocationObserver.observe(getViewLifecycleOwner(), mLocationObserverOwner);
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
            mViewModel.setLocation(location);
        }
    };

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_transaction, menu);
        mOptionsMenu = menu;

        mViewModel.hasLocation().removeObservers(this);
        mViewModel.hasLocation().observe(this, flag -> mOptionsMenu.findItem(R.id.menu_transaction_remove_location).setVisible(flag));
        mViewModel.canChangeLocation().removeObservers(this);
        mViewModel.canChangeLocation().observe(this, flag -> mOptionsMenu.findItem(R.id.menu_transaction_location).setVisible(flag));

        mOptionsMenu.findItem(R.id.menu_transaction_images).setVisible(!mViewModel.isScheduledMode());
//        mViewModel.canSetLocation().removeObservers(this);
//        mViewModel.canSetLocation().observe(this, flag -> {
////            mOptionsMenu.findItem(R.id.menu_transaction_location).setVisible(flag);
//        });
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                if (this.onBackPressed() && getActivity() != null) {
                    getActivity().onBackPressed();
                }
                return true;
            case R.id.menu_transaction_images:
                if (getActivity() != null) {
                    getActivity().startActivity(TransactionImagesActivity.newIntent(getContext()));
                }
                return true;
            case R.id.menu_transaction_location:
                if (getActivity() != null) {
                    LocationSelectionDialogFragment dialog;
                    Location location = mViewModel.getLocation();
                    if (location != null) {
                        dialog = LocationSelectionDialogFragment.newInstance(location.getLatitude(), location.getLongitude());
                    } else {
                        dialog = LocationSelectionDialogFragment.newInstance();
                    }
                    dialog.setOnLocationSelectionDialogListener((lat, lon) -> mViewModel.setManualLocation(lat, lon));
                    dialog.show(getActivity().getSupportFragmentManager(), "LocationSelectionDialog");
                }
                break;
            case R.id.menu_transaction_remove_location:
                if (getActivity() != null) {
                    new AlertDialog.Builder(getActivity())
                            .setTitle(R.string.transaction_remove_location)
                            .setMessage(R.string.transaction_remove_location_message)
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .setPositiveButton(R.string.transaction_remove_location, (di, what) -> mViewModel.removeLocation())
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
        Activity activity = getActivity();
        if (activity == null)
            return true;

        boolean confirmCancellation = PreferenceManager.getDefaultSharedPreferences(activity)
                .getBoolean(
                        PreferencesHelper.TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION,
                        true
                );
        if (hasChanged && confirmCancellation) {
            new AlertDialog.Builder(activity)
                    .setTitle(R.string.transaction_editor_has_changed)
                    .setMessage(R.string.transaction_editor_cancel_changes)
                    .setPositiveButton(R.string.transaction_editor_confirm_cancel,
                            (dialogInterface, what) -> getActivity().onBackPressed())
                    .setNegativeButton(R.string.dialog_no, null)
                    .show();
            return false;
        }
        return true;
    }

    @BindView(R.id.viewpager)
    ViewPager mViewPager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);

        View view = inflater.inflate(R.layout.fragment_transaction, container, false);

        mUnbinder = ButterKnife.bind(this, view);

        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity != null) {
            if (activity.getSupportActionBar() != null) {
                activity.getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            }
        }

        setupViewPager(mViewPager);

        TabLayout tabLayout = view.findViewById(R.id.tabs);
        tabLayout.setupWithViewPager(mViewPager);

        return view;
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        if (requestCode == ScannerHelper.SCAN_QR_CODE_REQUEST && resultCode == Activity.RESULT_OK && data != null) {
            String format = data.getStringExtra("SCAN_RESULT_FORMAT");
            if (!StringUtils.isEmpty(format) && format.toUpperCase().compareTo("QR_CODE") == 0) {
                String scanResult = data.getStringExtra("SCAN_RESULT");
                if (scanResult != null) {
                    String contents = scanResult.trim().replace("\u0000", "");
                    ReceiptInfo receiptInfo = ScannerHelper.parseReceipt(contents);
                    if (receiptInfo != null) {
                        //Transaction
                        int sign = receiptInfo.type == 1 ? -1 : 1;
                        BigDecimal amount = BigDecimal.valueOf(receiptInfo.amount * sign);
                        mViewModel.setDate(receiptInfo.date);
                        mViewModel.setAmount(amount);
                        //Splits
                        scanSplits(receiptInfo);
                    }
                }
            }
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @OnClick(R.id.transaction_edit_save)
    void saveTransactionClick() {
        if (getContext() == null || getActivity() == null || mViewPager == null || mViewPager.getAdapter() == null)
            return;

        mViewModel.save().filter(x -> x).doOnSuccess(x -> getActivity().onBackPressed()).subscribe();
//        mCompositeDisposable.add(mViewModel.save().filter(x -> x).subscribe(x -> getActivity().onBackPressed()));
    }

    private void scanSplits(String content) {
        ReceiptInfo receiptInfo = ScannerHelper.parseReceipt(content);
        scanSplits(receiptInfo);
    }

    private void scanSplits(ReceiptInfo receiptInfo) {
        if (getContext() != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            if (preferences.getBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, true)) {
                ReceiptInfoService svc = new ReceiptInfoService();
                mCompositeDisposable.add(
                        svc.login().retry(3)
                                .flatMap(logged -> {
                                    if (logged) {
                                        return svc.checkReceipt(receiptInfo.fn, receiptInfo.fd, receiptInfo.fpd, receiptInfo.type, receiptInfo.date, receiptInfo.amount).retry(3);
                                    }
                                    return Single.never();
                                })
                                .flatMap(present -> {
                                    if (present) {
                                        return svc.getReceipt(receiptInfo.fn, receiptInfo.fd, receiptInfo.fpd).retry(3);
                                    }
                                    if (getContext() != null) {
                                        new AlertDialog.Builder(getContext())
                                                .setTitle(R.string.receipt_not_found_title)
                                                .setMessage(R.string.receipt_not_found_message)
                                                .setNeutralButton(R.string.dialog_ok, (dialogInterface, which) -> {
                                                })
                                                .show();
                                    }
                                    return Single.never();
                                })
                                .subscribeOn(Schedulers.io())
                                .observeOn(AndroidSchedulers.mainThread())
                                .subscribe(receipt -> {
                                            if (receipt != null && getContext() != null) {
                                                mViewModel.resetSplits();
                                                List<Split> splits = new ArrayList<>();
                                                for (ReceiptInfoService.ReceiptItem item : receipt.items) {
                                                    Split split = new Split();
                                                    split.setAmount(BigDecimal.valueOf(item.sum));
                                                    split.setMemo(item.price + " x " + item.quantity + "\r\n" + item.name);
                                                    splits.add(split);
                                                }
                                                mViewModel.addSplits(splits);
                                            } else if (getContext() != null) {
                                                new AlertDialog.Builder(getContext())
                                                        .setTitle(R.string.receipt_no_data_title)
                                                        .setMessage(R.string.receipt_no_data_message)
                                                        .setNeutralButton(R.string.dialog_ok, (dialogInterface, which) -> {
                                                        })
                                                        .show();
                                            }
                                        },
                                        error -> {
                                            if (getContext() != null) {
                                                new AlertDialog.Builder(getContext())
                                                        .setTitle(R.string.receipt_error_title)
                                                        .setMessage(R.string.receipt_error_message)
                                                        .setNeutralButton(R.string.dialog_ok, (dialogInterface, which) -> {
                                                        })
                                                        .show();
                                            }
                                        })
                );
            }
        }
    }

    private void setupViewPager(ViewPager viewPager) {
        ViewPagerAdapter adapter = new ViewPagerAdapter(this.getChildFragmentManager());
        TransactionTransactionFragment transactionFragment = null;
        TransactionSplitsFragment splitsFragment = null;
        TransactionRecurringFragment recurringFragment = null;
        List<Fragment> fragments = this.getChildFragmentManager().getFragments();
        if (fragments.isEmpty()) {
            if (getArguments() != null) {
                transactionFragment = TransactionTransactionFragment.newInstance();
                splitsFragment = TransactionSplitsFragment.newInstance();
                if (mViewModel.isScheduledMode()) {
                    recurringFragment =
                            TransactionRecurringFragment.newInstance();
                }
            }
        } else {
            transactionFragment = (TransactionTransactionFragment) fragments.get(0);
            splitsFragment = (TransactionSplitsFragment) fragments.get(1);
            if (mViewModel.isScheduledMode()) {
                if (fragments.size() > 2) {
                    recurringFragment = (TransactionRecurringFragment) fragments.get(2);
                }
            }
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
        if (mViewModel.isScheduledMode() && recurringFragment != null) {
            adapter.addFragment(
                    recurringFragment,
                    getString(R.string.recurring_text)
            );
        }
        viewPager.setAdapter(adapter);
    }

    private static class ViewPagerAdapter extends FragmentPagerAdapter {
        private final List<Fragment> mFragmentList = new ArrayList<>();
        private final List<String> mFragmentTitleList = new ArrayList<>();

        ViewPagerAdapter(FragmentManager manager) {
            super(manager, FragmentPagerAdapter.BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT);
        }

        @NonNull
        @Override
        public Fragment getItem(int position) {
            return mFragmentList.get(position);
        }

        @Override
        public int getCount() {
            return mFragmentList.size();
        }

        void addFragment(Fragment fragment, String title) {
            mFragmentList.add(fragment);
            mFragmentTitleList.add(title);
        }

        @Override
        public CharSequence getPageTitle(int position) {
            return mFragmentTitleList.get(position);
        }
    }

}
