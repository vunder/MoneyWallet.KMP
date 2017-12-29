package ru.alexeystarchikov.moneywallet;


import android.arch.lifecycle.Observer;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.support.annotation.Nullable;
import android.support.design.widget.TabLayout;
import android.support.v4.app.Fragment;
import android.support.v4.app.FragmentManager;
import android.support.v4.app.FragmentPagerAdapter;
import android.support.v4.view.ViewPager;
import android.support.v7.app.AppCompatActivity;
import android.support.v7.widget.Toolbar;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Cloud.Models.TransactionModel;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.LocationSourceEnum;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;
import ru.alexeystarchikov.moneywallet.Services.SynchronizationService;
import ru.alexeystarchikov.moneywallet.helpers.LocationObserver;


/**
 * A simple {@link Fragment} subclass.
 * create an instance of this fragment.
 */
public class TransactionFragment extends Fragment {

    public static final String ARG_TRANSACTION_ID = TransactionFragment.class.getName() + ".TRANSACTION_ID";
    private static final String FIELD_TRANSACTION_ID = "TRANSACTION_ID";
    private static final String FIELD_POSITION = "POSITION";
    private static final String FIELD_OLD_TRANSACTION = "OLD_TRANSACTION";

    public TransactionFragment() {

    }

    public static TransactionFragment newInstance(int transactionId) {
        TransactionFragment fragment = new TransactionFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_TRANSACTION_ID, transactionId);
        fragment.setArguments(args);
        return fragment;
    }

    private int mTransactionId;
    private TransactionLocation mTransactionLocation;
    private Location mPosition;
    private LocationObserver mLocationObserver;
    private TransactionModel mOldTransaction;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mTransactionId = 0;
        if (getArguments() != null) {
            mTransactionId = getArguments().getInt(TransactionFragment.ARG_TRANSACTION_ID, 0);
        }
        if (mTransactionId > 0) {
            mTransactionLocation = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getTransactionDao()
                    .getLocation(mTransactionId);
            mOldTransaction = TransactionModel.toTransactionModel(mTransactionId, getActivity());
        } else {
            mOldTransaction = null;
        }

        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey(FIELD_TRANSACTION_ID)) {
                mTransactionId = savedInstanceState.getInt(FIELD_TRANSACTION_ID);
            }
            if (savedInstanceState.containsKey(FIELD_POSITION)) {
                mPosition = savedInstanceState.getParcelable(FIELD_POSITION);
            }
            if (savedInstanceState.containsKey(FIELD_OLD_TRANSACTION)) {
                mOldTransaction = savedInstanceState.getParcelable(FIELD_OLD_TRANSACTION);
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if (mLocationObserver == null) {
            mLocationObserver = new LocationObserver(getContext(), null);
        }
        mLocationObserver.observe(this, mLocationObserverOwner);
    }

    private Observer<Location> mLocationObserverOwner = new Observer<Location>() {
        @Override
        public void onChanged(@Nullable Location location) {
            mPosition = location;
        }
    };

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        if (mTransactionId > 0) {
            outState.putInt(FIELD_TRANSACTION_ID, mTransactionId);
        }
        if (mPosition != null) {
            outState.putParcelable(FIELD_POSITION, mPosition);
        }
        if (mOldTransaction != null) {
            outState.putParcelable(FIELD_OLD_TRANSACTION, mOldTransaction);
        }
    }

    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_transaction, menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.menu_transaction_location:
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
                });
                dialog.show(getActivity().getSupportFragmentManager(), "LocationSelectionDialog");
                break;
        }
        return super.onOptionsItemSelected(item);
    }

    private Toolbar mToolbar;
    private TabLayout mTabLayout;
    private ViewPager mViewPager;

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);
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
            //checking canSave
            for (Fragment fragment : ((ViewPagerAdapter)mViewPager.getAdapter()).getFragments()) {
                if (!((TransactionFragmentBase)fragment).canSave()) {
                    return;
                }
            }

            //Transaction oldTransaction

            //fragments processing
            int transactionId = 0;
            for (Fragment fragment : ((ViewPagerAdapter)mViewPager.getAdapter()).getFragments()) {
                transactionId = ((TransactionFragmentBase)fragment).saveTransaction(transactionId);
            }

            //updating location
            if (mTransactionLocation != null) {
                if (mTransactionLocation.getId() > 0) {
                    //there were no location before
                    MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                            .getTransactionDao()
                            .update(mTransactionLocation);
                } else {
                    //updating existing location
                    mTransactionLocation.setTransactionId(transactionId);
                    MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                            .getTransactionDao()
                            .add(mTransactionLocation);
                }
            } else if (mPosition != null) {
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
                    if (mPosition.getProvider().equals(LocationManager.GPS_PROVIDER)) {
                        mTransactionLocation.setLocationSource(LocationSourceEnum.Satellite);
                    } else if (mPosition.getProvider().equals(LocationManager.NETWORK_PROVIDER)) {
                        mTransactionLocation.setLocationSource(LocationSourceEnum.Cellular);
                    }
                }
                MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getTransactionDao()
                        .add(mTransactionLocation);
            }
            TransactionModel newTransaction = TransactionModel.toTransactionModel(transactionId, getActivity());
            SynchronizationService.getInstance(getActivity()).sendTransaction(mOldTransaction, newTransaction);
            getActivity().onBackPressed();
        });

        return view;
    }

    private void setupViewPager(ViewPager viewPager) {
        ViewPagerAdapter adapter = new ViewPagerAdapter(this.getChildFragmentManager());
        TransactionTransactionFragment transactionFragment;
        TransactionSplitsFragment splitsFragment;
        if (this.getChildFragmentManager().getFragments().size() == 0) {
            transactionFragment =
                    TransactionTransactionFragment.newInstance(getArguments().getInt(ARG_TRANSACTION_ID));
            splitsFragment =
                    TransactionSplitsFragment.newInstance(getArguments().getInt(ARG_TRANSACTION_ID));
        } else {
            transactionFragment = (TransactionTransactionFragment)this.getChildFragmentManager().getFragments().get(0);
            splitsFragment = (TransactionSplitsFragment)this.getChildFragmentManager().getFragments().get(1);
        }
        transactionFragment.setTransactionListener(new TransactionTransactionFragment.TransactionListener() {
            @Override
            public void onResetSplits() {
                splitsFragment.resetSplits();
            }

            @Override
            public void onAmountChanged(BigDecimal amount) {
//                getView().findViewById(R.id.transaction_edit_save).setEnabled(
//                        amount.compareTo(BigDecimal.ZERO) != 0
//                );
            }
        });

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
