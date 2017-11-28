package ru.alexeystarchikov.moneywallet;


import android.Manifest;
import android.app.DatePickerDialog;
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
import android.support.design.widget.TextInputEditText;
import android.support.v4.app.ActivityCompat;
import android.support.v4.app.Fragment;
import android.support.v4.content.ContextCompat;
import android.support.v7.widget.AppCompatAutoCompleteTextView;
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
 * Use the {@link TransactionFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class TransactionFragment extends Fragment {

    private static final String ARG_TRANSACTION_ID = "TRANSACTION_ID";
    private static final String FIELD_ACCOUNT_ID = "ACCOUNT_ID";
    private static final String FIELD_RECEIVER_ID = "RECEIVER_ID";
    private static final String FIELD_CATEGORY_ID = "CATEGORY_ID";
    private static final String FIELD_PROJECT_ID = "PROJECT_ID";
    private static final String FIELD_OTHER_ACCOUNT_ID = "OTHER_ACCOUNT_ID";
    private static final String FIELD_DATE_TIME = "DATE_TIME";
    private static final String FIELD_AMOUNT = "AMOUNT";
    private static final String FIELD_CONTACT = "CONTACT";
    private static final String FIELD_NUMBER = "NUMBER";
    private static final String FIELD_MEMO = "MEMO";
    private static final String FIELD_CONFIRMATION = "CONFIRMATION";
    private static final String FIELD_USE_LOCATION = "USE_LOCATION";
    private static final String FIELD_POSITION = "POSITION";
    private static final String TAG = TransactionFragment.class.getSimpleName();

    private int mTransactionId;
    private Transaction mTransaction;
    private Integer mOtherAccountId;
    private TransactionLocation mTransactionLocation;
    private Location mPosition;
    private LocationObserver mLocationObserver;

    public TransactionFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param transactionId Parameter 1.
     * @return A new instance of fragment TransactionFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static TransactionFragment newInstance(int transactionId) {
        TransactionFragment fragment = new TransactionFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_TRANSACTION_ID, transactionId);
        fragment.setArguments(args);
        return fragment;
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

    private static final int CONTACTS_PERMISSION_REQUEST = 1;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (ContextCompat.checkSelfPermission(getContext(),
                Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(getActivity(),
                    new String[] { Manifest.permission.READ_CONTACTS },
                    CONTACTS_PERMISSION_REQUEST);
        } else {
            createContactsAdapter();
        }

        if (getArguments() != null) {
            mTransactionId = getArguments().getInt(ARG_TRANSACTION_ID, 0);
        }
        if (mTransactionId > 0) {
            mTransaction = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getTransactionDao()
                    .get(mTransactionId);
            mTransactionLocation = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getTransactionDao()
                    .getLocation(mTransactionId);
        } else {
            mTransaction = new Transaction();
            mTransaction.setAccountId(
                    MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                            .getAccountDao()
                            .all()
                            .get(0)
                            .getId()
            );
        }

        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey(FIELD_ACCOUNT_ID)) {
                mTransaction.setAccountId(savedInstanceState.getInt(FIELD_ACCOUNT_ID));
            }
            if (savedInstanceState.containsKey(FIELD_OTHER_ACCOUNT_ID)) {
                mOtherAccountId = savedInstanceState.getInt(FIELD_OTHER_ACCOUNT_ID);
                mTransaction.setReceiverId(null);
                mTransaction.setCategoryId(null);
            } else {
                mOtherAccountId = null;
                if (savedInstanceState.containsKey(FIELD_RECEIVER_ID)) {
                    mTransaction.setReceiverId(savedInstanceState.getInt(FIELD_RECEIVER_ID));
                }
                if (savedInstanceState.containsKey(FIELD_CATEGORY_ID)) {
                    mTransaction.setCategoryId(savedInstanceState.getInt(FIELD_CATEGORY_ID));
                }
            }
            if (savedInstanceState.containsKey(FIELD_PROJECT_ID)) {
                mTransaction.setProjectId(savedInstanceState.getInt(FIELD_PROJECT_ID));
            }
            if (savedInstanceState.containsKey(FIELD_DATE_TIME)) {
                mTransaction.setDate((Date)savedInstanceState.getSerializable(FIELD_DATE_TIME));
            }
            if (savedInstanceState.containsKey(FIELD_AMOUNT)) {
                mTransaction.setAmount((BigDecimal)savedInstanceState.getSerializable(FIELD_AMOUNT));
            }
            if (savedInstanceState.containsKey(FIELD_CONTACT)) {
                mTransaction.setContact(savedInstanceState.getString(FIELD_CONTACT));
            }
            if (savedInstanceState.containsKey(FIELD_NUMBER)) {
                mTransaction.setNumber(savedInstanceState.getString(FIELD_NUMBER));
            }
            if (savedInstanceState.containsKey(FIELD_MEMO)) {
                mTransaction.setMemo(savedInstanceState.getString(FIELD_MEMO));
            }
            if (savedInstanceState.containsKey(FIELD_CONFIRMATION)) {
                mTransaction.setConfirmed(savedInstanceState.getBoolean(FIELD_CONFIRMATION));
            }
            if (savedInstanceState.containsKey(FIELD_POSITION)) {
                mPosition = savedInstanceState.getParcelable(FIELD_POSITION);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        switch (requestCode) {
            case CONTACTS_PERMISSION_REQUEST:
                if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED){
                    createContactsAdapter();
                }
                break;
            default:
                super.onRequestPermissionsResult(requestCode, permissions, grantResults);
                break;
        }
    }

    private void createContactsAdapter() {
        mContactAdapter = new ArrayAdapter<String>(
                getContext(),
                android.R.layout.simple_dropdown_item_1line,
                getContactList()
        );
        if (mContactTextView != null) {
            mContactTextView.setAdapter(mContactAdapter);
        }
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putInt(FIELD_ACCOUNT_ID, mTransaction.getAccountId());
        if (mOtherAccountId != null && mOtherAccountId > 0) {
            outState.putInt(FIELD_OTHER_ACCOUNT_ID, mOtherAccountId);
        } else {
            if (mTransaction.getReceiverId() != null) {
                outState.putInt(FIELD_RECEIVER_ID, mTransaction.getReceiverId());
            }
            if (mTransaction.getCategoryId() != null) {
                outState.putInt(FIELD_CATEGORY_ID, mTransaction.getCategoryId());
            }
        }
        if (mTransaction.getProjectId() != null) {
            outState.putInt(FIELD_PROJECT_ID, mTransaction.getProjectId());
        }
        outState.putSerializable(FIELD_DATE_TIME, mTransaction.getDate());
        outState.putSerializable(FIELD_AMOUNT, mTransaction.getAmount());
        if (mTransaction.getContact() != null && mTransaction.getContact().trim().length() > 0) {
            outState.putString(FIELD_CONTACT, mTransaction.getContact().trim());
        }
        if (mTransaction.getNumber() != null && mTransaction.getNumber().trim().length() > 0) {
            outState.putString(FIELD_NUMBER, mTransaction.getNumber().trim());
        }
        if (mTransaction.getMemo() != null && mTransaction.getMemo().trim().length() > 0) {
            outState.putString(FIELD_MEMO, mTransaction.getMemo().trim());
        }
        outState.putBoolean(FIELD_CONFIRMATION, mTransaction.isConfirmed());
        if (mPosition != null) {
            outState.putParcelable(FIELD_POSITION, mPosition);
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

    private Currency mCurrency;
    private TextView mDateTextView;
    private TextView mTimeTextView;
    private Button mAmountButton;
    private Button mCategoryButton;
    private Button mReceiverButton;
    private Button mAccountButton;
    private CheckBox mConfirmation;
    private Switch mUseLocationSwitch;
    private TextInputEditText mMemoEditText;
    private Button mProjectButton;
    private TextInputEditText mNumberEditText;
    private AppCompatAutoCompleteTextView mContactTextView;
    private ArrayAdapter<String> mContactAdapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_transaction, container, false);

        ((LinearLayout)view.findViewById(R.id.transaction_edit_scrollViewLayout)).addView(inflater.inflate(R.layout.fragment_transaction_transaction, container, false));
        LinearLayout linearLayout = new LinearLayout(getContext());
        linearLayout.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        DisplayMetrics metrics = getContext().getResources().getDisplayMetrics();
        lp.setMargins(0, 0, 0,
                (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 80, getResources().getDisplayMetrics()));
        linearLayout.setLayoutParams(lp);
        ((LinearLayout)view.findViewById(R.id.transaction_edit_scrollViewLayout)).addView(linearLayout);

        view.findViewById(R.id.transaction_edit_save).setEnabled(
                mTransaction.getAmount().compareTo(BigDecimal.ZERO) != 0
        );
        view.findViewById(R.id.transaction_edit_save).setOnClickListener(v -> {
            //updating balance
            Account account = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getAccountDao()
                    .get(mTransaction.getAccountId());
            if (account.getBalance() == null) {
                account.setBalance(BigDecimal.valueOf(
                        MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                                .getAccountDao()
                                .getBalance(account.getId())
                        )
                );
                MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getAccountDao()
                        .update(account);
            }
            if (mTransaction.getId() > 0) {
                Transaction oldTransaction = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getTransactionDao()
                        .get(mTransactionId);
                account.setBalance(account.getBalance().subtract(oldTransaction.getAmount()).add(mTransaction.getAmount()));
            } else {
                account.setBalance(account.getBalance().add(mTransaction.getAmount()));
            }
            MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getAccountDao()
                    .update(account);

            if (mTransaction.getId() > 0) {
                MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getTransactionDao()
                        .update(mTransaction);
            } else {
                mTransactionId = (int)MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getTransactionDao()
                        .add(mTransaction);
            }
            //updating location
            if (mTransactionLocation != null) {
                if (mTransactionLocation.getId() > 0) {
                    MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                            .getTransactionDao()
                            .update(mTransactionLocation);
                } else {
                    mTransactionLocation.setTransactionId(mTransactionId);
                    MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                            .getTransactionDao()
                            .add(mTransactionLocation);
                }
            } else if (mPosition != null) {
                mTransactionLocation = new TransactionLocation();
                mTransactionLocation.setTransactionId(mTransactionId);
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
            getActivity().onBackPressed();
        });

        updateCurrency();

        mDateTextView = view.findViewById(R.id.transaction_edit_date);
        mDateTextView.setText(DateFormat.getDateInstance().format(mTransaction.getDate()));
        mDateTextView.setClickable(true);
        mDateTextView.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(mTransaction.getDate());
            DatePickerDialog datePickerDialog = new DatePickerDialog(getActivity(),
                    new DatePickerDialog.OnDateSetListener() {
                        @Override
                        public void onDateSet(DatePicker datePicker, int year, int month, int dayOfMonth) {
                            Calendar calendar = Calendar.getInstance();
                            calendar.setTime(mTransaction.getDate());
                            calendar.set(Calendar.YEAR, year);
                            calendar.set(Calendar.MONTH, month);
                            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                            mTransaction.setDate(calendar.getTime());
                            mDateTextView.setText(DateFormat.getDateInstance().format(mTransaction.getDate()));
                        }
                    },
                    calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)
            );
            datePickerDialog.show();
        });

        mTimeTextView = view.findViewById(R.id.transaction_edit_time);
        mTimeTextView.setText(DateFormat.getTimeInstance(DateFormat.MEDIUM).format(mTransaction.getDate()));
        mTimeTextView.setClickable(true);
        mTimeTextView.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(mTransaction.getDate());
            TimePickerDialog timePickerDialog = new TimePickerDialog(getActivity(),
                    new TimePickerDialog.OnTimeSetListener() {
                        @Override
                        public void onTimeSet(TimePicker timePicker, int hourOfDay, int minute) {
                            Calendar calendar = Calendar.getInstance();
                            calendar.setTime(mTransaction.getDate());
                            calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                            calendar.set(Calendar.MINUTE, minute);
                            mTransaction.setDate(calendar.getTime());
                            mTimeTextView.setText(DateFormat.getTimeInstance(DateFormat.MEDIUM).format(mTransaction.getDate()));
                        }
                    },
                    calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE),
                    android.text.format.DateFormat.is24HourFormat(getActivity())
            );
            timePickerDialog.show();
        });

        mAmountButton = view.findViewById(R.id.transaction_edit_amount);
        updateAmount();
        mAmountButton.setOnClickListener(v -> {
            AmountDialogFragment dialog = AmountDialogFragment.newInstance(mTransaction.getAmount(), mCurrency);
            dialog.setAmountDialogListener(amount -> {
                mTransaction.setAmount(amount);
                view.findViewById(R.id.transaction_edit_save).setEnabled(
                        mTransaction.getAmount().compareTo(BigDecimal.ZERO) != 0
                );
                updateAmount();
            });
            dialog.show(getActivity().getSupportFragmentManager(), "AmountEditDialog");
        });

        mCategoryButton = view.findViewById(R.id.transaction_edit_category);
        if (mTransaction.getCategoryId() != null) {
            mCategoryButton.setText(
                    MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                            .getCategoryDao()
                            .get(mTransaction.getCategoryId())
                            .getFullName()
            );
        } else {
            mCategoryButton.setText(R.string.EmptyText);
        }
        mCategoryButton.setOnClickListener(v -> {
            CategorySelectionDialogFragment fragment =
                    CategorySelectionDialogFragment.newInstance(mTransaction.getCategoryId());
            fragment.setOnCategorySelectionDialogListener(category -> {
                mCategoryButton.setText(category.getFullName());
                mTransaction.setCategoryId(category.getId());
            });
            fragment.show(getFragmentManager(), "Category");
        });
        view.findViewById(R.id.transaction_edit_category_clear).setOnClickListener(v -> {
            mCategoryButton.setText(R.string.EmptyText);
            mTransaction.setCategoryId(null);
        });

        mReceiverButton = view.findViewById(R.id.transaction_edit_receiver);
        if (mTransaction.getReceiverId() != null) {
            mReceiverButton.setText(
                    MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                            .getReceiverDao()
                            .get(mTransaction.getReceiverId())
                            .getName()
            );
        } else {
            mReceiverButton.setText(R.string.EmptyText);
        }
        mReceiverButton.setOnClickListener(v -> {
            ReceiverSelectionDialogFragment fragment =
                    ReceiverSelectionDialogFragment.newInstance(mTransaction.getReceiverId());
            fragment.setOnReceiverSelectionDialogListener(receiver -> {
                mReceiverButton.setText(receiver.getName());
                mTransaction.setReceiverId(receiver.getId());
            });
            fragment.show(getFragmentManager(), "Receiver");
        });
        view.findViewById(R.id.transaction_edit_receiver_clear).setOnClickListener(v -> {
            mReceiverButton.setText(R.string.EmptyText);
            mTransaction.setReceiverId(null);
        });

        mAccountButton = view.findViewById(R.id.transaction_edit_account);
        mAccountButton.setText(
                MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getAccountDao()
                        .get(mTransaction.getAccountId())
                        .getName()
        );
        mAccountButton.setOnClickListener(v -> {
            AccountSelectionDialogFragment fragment =
                    AccountSelectionDialogFragment.newInstance(mTransaction.getAccountId());
            fragment.setOnAccountSelectionDialogListener(account -> {
                mAccountButton.setText(account.getName());
                mTransaction.setAccountId(account.getId());
                updateCurrency();
            });
            fragment.show(getFragmentManager(), "Account");
        });

        mConfirmation = view.findViewById(R.id.transaction_edit_confirmation);
        mConfirmation.setChecked(mTransaction.isConfirmed());

        mUseLocationSwitch = view.findViewById(R.id.transaction_edit_use_location);

        mMemoEditText = view.findViewById(R.id.transaction_edit_memo);
        mMemoEditText.setText(mTransaction.getMemo());
        mMemoEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                mTransaction.setMemo(mMemoEditText.getText().toString());
            }

            @Override
            public void afterTextChanged(Editable editable) {

            }
        });

        mProjectButton = view.findViewById(R.id.transaction_edit_project);
        if (mTransaction.getProjectId() != null) {
            mProjectButton.setText(
                    MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                            .getProjectDao()
                            .get(mTransaction.getProjectId())
                            .getFullName()
            );
        } else {
            mProjectButton.setText(R.string.EmptyText);
        }
        mProjectButton.setOnClickListener(v -> {
            ProjectSelectionDialogFragment fragment =
                    ProjectSelectionDialogFragment.newInstance(mTransaction.getProjectId());
            fragment.setOnProjectSelectionDialogListener(project -> {
                mProjectButton.setText(project.getFullName());
                mTransaction.setProjectId(project.getId());
            });
            fragment.show(getFragmentManager(), "Project");
        });
        view.findViewById(R.id.transaction_edit_project_clear).setOnClickListener(v -> {
            mProjectButton.setText(R.string.EmptyText);
            mTransaction.setProjectId(null);
        });

        mNumberEditText = view.findViewById(R.id.transaction_edit_number);
        mNumberEditText.setText(mTransaction.getNumber());
        mNumberEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                mTransaction.setNumber(mNumberEditText.getText().toString());
            }

            @Override
            public void afterTextChanged(Editable editable) {

            }
        });

        mContactTextView = view.findViewById(R.id.transaction_edit_contact);
        mContactTextView.setText(mTransaction.getContact());
        mContactTextView.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                mTransaction.setContact(mContactTextView.getText().toString());
            }

            @Override
            public void afterTextChanged(Editable editable) {

            }
        });
        if (mContactAdapter != null) {
            mContactTextView.setAdapter(mContactAdapter);
        }

        return view;
    }

    private List<String> getContactList() {
        List<String> contacts = new ArrayList<>();
        ContentResolver cr = getActivity().getContentResolver();
        Cursor cur = cr.query(ContactsContract.Contacts.CONTENT_URI,
                null, null, null, null);

        if ((cur != null ? cur.getCount() : 0) > 0) {
            while (cur != null && cur.moveToNext()) {
                String id = cur.getString(
                        cur.getColumnIndex(ContactsContract.Contacts._ID));
                String name = cur.getString(cur.getColumnIndex(
                        ContactsContract.Contacts.DISPLAY_NAME));

                contacts.add(name);

//                if (cur.getInt(cur.getColumnIndex(
//                        ContactsContract.Contacts.HAS_PHONE_NUMBER)) > 0) {
//                    Cursor pCur = cr.query(
//                            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
//                            null,
//                            ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?",
//                            new String[]{id}, null);
//                    while (pCur.moveToNext()) {
//                        String phoneNo = pCur.getString(pCur.getColumnIndex(
//                                ContactsContract.CommonDataKinds.Phone.NUMBER));
//                        Log.i(TAG, "Name: " + name);
//                        Log.i(TAG, "Phone Number: " + phoneNo);
//                    }
//                    pCur.close();
//                }
            }
        }
        if(cur != null){
            cur.close();
        }
        return contacts;
    }

    private void updateCurrency() {
        mCurrency = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getCurrencyDao()
                .getForAccount(mTransaction.getAccountId());
        updateAmount();
    }

    private void updateAmount() {
        if (mAmountButton != null) {
            mAmountButton.setText(mCurrency.amountToText(mTransaction.getAmount()));
        }
    }

}
