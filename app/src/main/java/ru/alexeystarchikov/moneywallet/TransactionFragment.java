package ru.alexeystarchikov.moneywallet;


import android.Manifest;
import android.app.DatePickerDialog;
import android.app.FragmentTransaction;
import android.app.TimePickerDialog;
import android.arch.lifecycle.Observer;
import android.content.ContentResolver;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.design.widget.TabLayout;
import android.support.design.widget.TextInputEditText;
import android.support.v4.app.ActivityCompat;
import android.support.v4.app.Fragment;
import android.support.v4.app.FragmentManager;
import android.support.v4.app.FragmentPagerAdapter;
import android.support.v4.content.ContextCompat;
import android.support.v4.view.ViewPager;
import android.support.v7.app.AppCompatActivity;
import android.support.v7.widget.AppCompatAutoCompleteTextView;
import android.support.v7.widget.Toolbar;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;

import java.math.BigDecimal;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.LocationSourceEnum;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;
import ru.alexeystarchikov.moneywallet.helpers.LocationObserver;


/**
 * A simple {@link Fragment} subclass.
 * create an instance of this fragment.
 */
public class TransactionFragment extends Fragment {

    public static final String ARG_TRANSACTION_ID = "TRANSACTION_ID";

    public TransactionFragment() {

    }

    public static TransactionFragment newInstance(int transactionId) {
        TransactionFragment fragment = new TransactionFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_TRANSACTION_ID, transactionId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    private Toolbar mToolbar;
    private TabLayout mTabLayout;
    private ViewPager mViewPager;

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
//        setHasOptionsMenu(true);
        View view = inflater.inflate(R.layout.fragment_transaction, container, false);

        mToolbar = view.findViewById(R.id.toolbar);
        ((AppCompatActivity)getActivity()).setSupportActionBar(mToolbar);
        //((AppCompatActivity)getActivity()).getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        mViewPager = view.findViewById(R.id.viewpager);
        setupViewPager(mViewPager);

        mTabLayout = view.findViewById(R.id.tabs);
        mTabLayout.setupWithViewPager(mViewPager);

//        view.findViewById(R.id.transaction_edit_save).setEnabled(
//                mTransaction.getAmount().compareTo(BigDecimal.ZERO) != 0
//        );
        view.findViewById(R.id.transaction_edit_save).setOnClickListener(v -> {
            for (Fragment fragment : ((ViewPagerAdapter)mViewPager.getAdapter()).getFragments()) {
                ((TransactionFragmentBase)fragment).saveTransaction();
            }
//            //updating balance
//            Account account = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
//                    .getAccountDao()
//                    .get(mTransaction.getAccountId());
//            if (account.getBalance() == null) {
//                account.setBalance(BigDecimal.valueOf(
//                        MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
//                                .getAccountDao()
//                                .getBalance(account.getId())
//                        )
//                );
//                MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
//                        .getAccountDao()
//                        .update(account);
//            }
//            if (mTransaction.getId() > 0) {
//                Transaction oldTransaction = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
//                        .getTransactionDao()
//                        .get(mTransactionId);
//                account.setBalance(account.getBalance().subtract(oldTransaction.getAmount()).add(mTransaction.getAmount()));
//            } else {
//                account.setBalance(account.getBalance().add(mTransaction.getAmount()));
//            }
//            MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
//                    .getAccountDao()
//                    .update(account);
//
//            if (mTransaction.getId() > 0) {
//                MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
//                        .getTransactionDao()
//                        .update(mTransaction);
//            } else {
//                mTransactionId = (int)MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
//                        .getTransactionDao()
//                        .add(mTransaction);
//            }
//            //updating location
//            if (mTransactionLocation != null) {
//                if (mTransactionLocation.getId() > 0) {
//                    MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
//                            .getTransactionDao()
//                            .update(mTransactionLocation);
//                } else {
//                    mTransactionLocation.setTransactionId(mTransactionId);
//                    MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
//                            .getTransactionDao()
//                            .add(mTransactionLocation);
//                }
//            } else if (mPosition != null) {
//                mTransactionLocation = new TransactionLocation();
//                mTransactionLocation.setTransactionId(mTransactionId);
//                mTransactionLocation.setLatitude(mPosition.getLatitude());
//                mTransactionLocation.setLongitude(mPosition.getLongitude());
//                mTransactionLocation.setAccuracy(mPosition.getAccuracy());
//                if (mPosition.hasAltitude()) {
//                    mTransactionLocation.setAltitude(mPosition.getAltitude());
//                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//                        if (mPosition.hasVerticalAccuracy()) {
//                            mTransactionLocation.setAltitudeAccuracy((double) mPosition.getVerticalAccuracyMeters());
//                        }
//                    }
//                    if (mPosition.getProvider().equals(LocationManager.GPS_PROVIDER)) {
//                        mTransactionLocation.setLocationSource(LocationSourceEnum.Satellite);
//                    } else if (mPosition.getProvider().equals(LocationManager.NETWORK_PROVIDER)) {
//                        mTransactionLocation.setLocationSource(LocationSourceEnum.Cellular);
//                    }
//                }
//                MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
//                        .getTransactionDao()
//                        .add(mTransactionLocation);
//            }
//            getActivity().onBackPressed();
        });

        return view;
    }

    private void setupViewPager(ViewPager viewPager) {
        ViewPagerAdapter adapter = new ViewPagerAdapter(this.getChildFragmentManager());
        TransactionTransactionFragment transactionFragment =
                TransactionTransactionFragment.newInstance(getArguments().getInt(ARG_TRANSACTION_ID));
        TransactionSplitsFragment splitsFragment =
                TransactionSplitsFragment.newInstance(getArguments().getInt(ARG_TRANSACTION_ID));
        splitsFragment.setTransactionListener(hasSplits -> {
            transactionFragment.setHasSplits(hasSplits);
        });
        adapter.addFragment(
                transactionFragment,
                getString(R.string.transaction_text)
        );
        adapter.addFragment(
                splitsFragment,
                getString(R.string.splits_text)
        );
        viewPager.setAdapter(adapter);
    }

    private class ViewPagerAdapter extends FragmentPagerAdapter {
        private final List<Fragment> mFragmentList = new ArrayList<>();
        private final List<String> mFragmentTitleList = new ArrayList<>();

        public ViewPagerAdapter(FragmentManager manager) {
            super(manager);
        }

        @Override
        public Fragment getItem(int position) {
            return mFragmentList.get(position);
        }

        @Override
        public int getCount() {
            return mFragmentList.size();
        }

        public void addFragment(Fragment fragment, String title) {
            mFragmentList.add(fragment);
            mFragmentTitleList.add(title);
        }

        @Override
        public CharSequence getPageTitle(int position) {
            return mFragmentTitleList.get(position);
        }

        public List<Fragment> getFragments() {
            return mFragmentList;
        }
    }

}
