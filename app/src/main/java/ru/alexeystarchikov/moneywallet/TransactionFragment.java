package ru.alexeystarchikov.moneywallet;

import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.Observer;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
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
import com.google.android.material.tabs.TabLayoutMediator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.inject.Inject;

import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.Single;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dialogs.LocationSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Preferences.ShortcutsHelper;
import ru.alexeystarchikov.moneywallet.Services.ReceiptInfoService;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel;
import ru.alexeystarchikov.moneywallet.ViewModels.ViewModelFactory;
import ru.alexeystarchikov.moneywallet.helpers.LocationObserver;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.ReceiptInfo;
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper;

public class TransactionFragment extends Fragment implements OnBackPressed {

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
    MoneyWalletDatabase database;
    @Inject
    ViewModelProvider.Factory viewModelFactory;

    private LocationObserver locationObserver;
    private Menu optionsMenu;
    private boolean hasChanged;
    private boolean forceClosure;
    private TransactionEditViewModel viewModel;
    private Unbinder unbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        forceClosure = false;
        FragmentActivity activity = getActivity();
        if (activity != null) {
            ((App) activity.getApplication()).getAppComponent().inject(this);
            if (viewModelFactory instanceof ViewModelFactory) {
                ((ViewModelFactory) viewModelFactory).clear();
            }
            viewModel = new ViewModelProvider(activity, viewModelFactory).get(TransactionEditViewModel.class);
        }

        if (getArguments() != null && savedInstanceState == null) {
            int transactionId = getArguments().getInt(ARG_TRANSACTION_ID, 0);
            boolean duplicate = getArguments().getBoolean(ARG_DUPLICATE, false);
            boolean scheduleMode = getArguments().getBoolean(ARG_SCHEDULE_FLAG, false);
            boolean editAndExecute = getArguments().getBoolean(ARG_EDIT_AND_EXECUTE, false);
            viewModel.init(transactionId, duplicate, scheduleMode, editAndExecute, getArguments());
            if (getActivity() != null && getActivity().getIntent() != null && getActivity().getIntent().getExtras() != null) {
                Bundle extras = getActivity().getIntent().getExtras();
                if (extras.containsKey(TransactionActivity.EXTRA_RECEIPT_INFO)) {
                    scanSplits(extras.getString(TransactionActivity.EXTRA_RECEIPT_INFO));
                }
                //Initializing shortcut data
                if (ShortcutsHelper.hasData(extras)) {
                    viewModel.initFromTransaction(ShortcutsHelper.bundleToTransaction(extras), ShortcutsHelper.bundleToTags(extras));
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
        viewModel.editMode().observe(getViewLifecycleOwner(), flag -> {
            Activity activity = getActivity();
            if (activity != null) {
                activity.setTitle(flag ? R.string.transaction_edit_title : R.string.transaction_create_title);
            }
        });
        viewModel.hasChanged().observe(getViewLifecycleOwner(), flag -> hasChanged = flag);
        viewModel.canTrackLocation().observe(getViewLifecycleOwner(), trackLocation -> {
            if (trackLocation) {
                lookupForLocation();
            } else {
                stopLocation();
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == LOCATION_PERMISSION_REQUEST
                && permissions.length > 0
                &&  grantResults.length > 0
                && permissions[0].equals(Manifest.permission.ACCESS_FINE_LOCATION)
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            Boolean value = viewModel.canTrackLocation().getValue();
            if (value != null && value) {
                lookupForLocation();
            }
        }
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    }

    @Override
    public void onDestroyView() {
        if (unbinder != null) {
            unbinder.unbind();
        }
        super.onDestroyView();
    }

    private static final int LOCATION_PERMISSION_REQUEST = 1;

    private void lookupForLocation() {
        Activity activity = getActivity();
        if (activity != null) {
            if (ActivityCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_DENIED) {
                if (ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION)) {
                    new AlertDialog.Builder(activity)
                            .setTitle(R.string.dialog_permissions_location_request_title)
                            .setMessage(R.string.dialog_permissions_location_request_message)
                            .setPositiveButton(R.string.dialog_permissions_request, (di, w) -> requestLocationPermission(getActivity()))
                            .setNegativeButton(R.string.dialog_permissions_deny, null)
                            .show();
                } else {
                    requestLocationPermission(activity);
                }
                return;
            }

            if (locationObserver == null) {
                locationObserver = new LocationObserver(activity);
            } else {
                locationObserver.removeObserver(mLocationObserverOwner);
            }
            locationObserver.observe(getViewLifecycleOwner(), mLocationObserverOwner);
        }
    }

    private void stopLocation() {
        if (locationObserver != null) {
            locationObserver.removeObserver(mLocationObserverOwner);
        }
    }

    private void requestLocationPermission(Activity activity) {
        ActivityCompat.requestPermissions(activity, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST);
    }

    private Observer<Location> mLocationObserverOwner = new Observer<Location>() {
        @Override
        public void onChanged(@Nullable Location location) {
            viewModel.setLocation(location);
        }
    };

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_transaction, menu);
        optionsMenu = menu;

        viewModel.hasLocation().removeObservers(this);
        viewModel.hasLocation().observe(this, flag -> optionsMenu.findItem(R.id.menu_transaction_remove_location).setVisible(flag));
        viewModel.canChangeLocation().removeObservers(this);
        viewModel.canChangeLocation().observe(this, flag -> optionsMenu.findItem(R.id.menu_transaction_location).setVisible(flag));

        updateLocationMenuItems(getContext());

        optionsMenu.findItem(R.id.menu_transaction_images).setVisible(!viewModel.isScheduledMode());
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.menu_transaction_images:
                if (getActivity() != null) {
                    getActivity().startActivity(TransactionImagesActivity.newIntent(getContext()));
                }
                return true;
            case R.id.menu_transaction_location:
                if (getActivity() != null) {
                    LocationSelectionDialogFragment dialog;
                    Location location = viewModel.getLocation();
                    if (location != null) {
                        dialog = LocationSelectionDialogFragment.newInstance(location.getLatitude(), location.getLongitude());
                    } else {
                        dialog = LocationSelectionDialogFragment.newInstance();
                    }
                    dialog.setOnLocationSelectionDialogListener((lat, lon) -> viewModel.setManualLocation(lat, lon));
                    dialog.show(getActivity().getSupportFragmentManager(), "LocationSelectionDialog");
                }
                break;
            case R.id.menu_transaction_remove_location:
                if (getActivity() != null) {
                    new AlertDialog.Builder(getActivity())
                            .setTitle(R.string.transaction_remove_location)
                            .setMessage(R.string.transaction_remove_location_message)
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .setPositiveButton(R.string.transaction_remove_location, (di, what) -> viewModel.removeLocation())
                            .show();
                }
                break;
            case R.id.menu_transaction_scan_qr:
                ScannerHelper.startScanActivity(this);
                break;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onResume() {
        super.onResume();
        updateLocationMenuItems(getContext());
    }

    @Override
    public boolean onBackPressed() {
        if (forceClosure)
            return true;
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
                            (dialogInterface, what) -> {
                                forceClosure = true;
                                getActivity().onBackPressed();
                            })
                    .setNegativeButton(R.string.dialog_no, null)
                    .show();
            return false;
        }
        return true;
    }

    @BindView(R.id.tabs)
    TabLayout tabLayout;
    @BindView(R.id.viewpager)
    ViewPager2 mViewPager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);

        View view = inflater.inflate(R.layout.fragment_transaction, container, false);

        unbinder = ButterKnife.bind(this, view);

        if (getActivity() != null) {
            mViewPager.setAdapter(new FragmentStateAdapter(getActivity()) {
                @NonNull
                @Override
                public Fragment createFragment(int position) {
                    switch (position) {
                        case 0:
                            return TransactionTransactionFragment.newInstance();
                        case 1:
                            return TransactionSplitsFragment.newInstance();
                        case 2:
                            return TransactionRecurringFragment.newInstance();
                    }
                    return TransactionTransactionFragment.newInstance();
                }

                @Override
                public int getItemCount() {
                    return viewModel.isScheduledMode() ? 3 : 2;
                }
            });
            new TabLayoutMediator(tabLayout, mViewPager,
                    (tab, position) -> {
                        switch (position) {
                            case 0:
                                tab.setText(R.string.transaction_text);
                                break;
                            case 1:
                                tab.setText(R.string.splits_text);
                                break;
                            case 2:
                                tab.setText(R.string.recurring_text);
                                break;
                        }
                    }
            ).attach();
        }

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
                        viewModel.setDate(receiptInfo.date);
                        viewModel.setAmount(amount);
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
        if (getActivity() == null)
            return;

        viewModel.save().filter(x -> x).doOnSuccess(x -> getActivity().onBackPressed()).subscribe();
    }

    private void updateLocationMenuItems(Context context) {
        if (optionsMenu != null) {
            optionsMenu.findItem(R.id.menu_transaction_location).setVisible(
                    ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            );
        }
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
                        .doOnSuccess(receipt -> {
                            if (receipt != null && getContext() != null) {
                                viewModel.resetSplits();
                                List<Split> splits = new ArrayList<>();
                                for (ReceiptInfoService.ReceiptItem item : receipt.items) {
                                    Split split = new Split();
                                    split.setAmount(BigDecimal.valueOf(item.sum));
                                    split.setMemo(item.price + " x " + item.quantity + "\r\n" + item.name);
                                    splits.add(split);
                                }
                                viewModel.addSplits(splits);
                            } else if (getContext() != null) {
                                new AlertDialog.Builder(getContext())
                                        .setTitle(R.string.receipt_no_data_title)
                                        .setMessage(R.string.receipt_no_data_message)
                                        .setNeutralButton(R.string.dialog_ok, (dialogInterface, which) -> {
                                        })
                                        .show();
                            }
                        })
                        .doOnError(error -> {
                            if (getContext() != null) {
                                new AlertDialog.Builder(getContext())
                                        .setTitle(R.string.receipt_error_title)
                                        .setMessage(R.string.receipt_error_message)
                                        .setNeutralButton(R.string.dialog_ok, (dialogInterface, which) -> {
                                        })
                                        .show();
                            }
                        })
                        .subscribe();
            }
        }
    }
}
