package ru.alexeystarchikov.moneywallet;


import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.os.Bundle;
import android.support.design.widget.TextInputEditText;
import android.support.v4.app.Fragment;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;

import java.lang.reflect.Array;
import java.math.BigDecimal;
import java.text.DateFormat;
import java.text.DecimalFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.Transaction;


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
    private static final String FIELD_LOCATION = "LOCATION";

    private int mTransactionId;
    private Transaction mTransaction;
    private Integer mOtherAccountId;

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
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            mTransactionId = getArguments().getInt(ARG_TRANSACTION_ID, 0);
        }
        if (mTransactionId > 0) {
            mTransaction = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getTransactionDao()
                    .get(mTransactionId);
        } else {
            mTransaction = new Transaction();
            mTransaction.setAccountId(
                    MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                            .getAccountDao()
                            .getAll()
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
        }
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putInt(FIELD_ACCOUNT_ID, mTransaction.getAccountId());
        if (mOtherAccountId > 0) {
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
    }

    private Currency mCurrency;
    private TextView mDateTextView;
    private TextView mTimeTextView;
    private TextView mAmountTextView;
    private Spinner mCategorySpinner;
    private Spinner mReceiverSpinner;
    private Spinner mAccountSpinner;
    private CheckBox mConfirmation;
    private Switch mUseLocationSwitch;
    private TextInputEditText mMemoEditText;
    private Spinner mProjectSpinner;
    private TextInputEditText mNumberEditText;
    private TextInputEditText mContactEditText;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_transaction, container, false);

        view.findViewById(R.id.transaction_edit_save).setEnabled(
                mTransaction.getAmount().compareTo(BigDecimal.ZERO) != 0
        );
        view.findViewById(R.id.transaction_edit_save).setOnClickListener(v -> {
            if (mTransaction.getId() > 0) {
                MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getTransactionDao()
                        .update(mTransaction);
            } else {
                MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getTransactionDao()
                        .add(mTransaction);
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
                }
                account.setBalance(account.getBalance().add(mTransaction.getAmount()));
                MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getAccountDao()
                        .update(account);
            }
            getActivity().onBackPressed();
        });

        updateCurrency();

        mDateTextView = view.findViewById(R.id.transaction_edit_date);
        mDateTextView.setText(DateFormat.getDateInstance().format(mTransaction.getDate()));
        mDateTextView.setClickable(true);
        mDateTextView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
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
            }
        });

        mTimeTextView = view.findViewById(R.id.transaction_edit_time);
        mTimeTextView.setText(DateFormat.getTimeInstance(DateFormat.MEDIUM).format(mTransaction.getDate()));
        mTimeTextView.setClickable(true);
        mTimeTextView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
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
            }
        });

        mAmountTextView = view.findViewById(R.id.transaction_edit_amount);
        updateAmount();
        mAmountTextView.setClickable(true);
        mAmountTextView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                AmountDialogFragment dialog = AmountDialogFragment.newInstance(mTransaction.getAmount(), mCurrency);
                dialog.setAmountDialogListener(amount -> {
                    mTransaction.setAmount(amount);
                    view.findViewById(R.id.transaction_edit_save).setEnabled(
                            mTransaction.getAmount().compareTo(BigDecimal.ZERO) != 0
                    );
                    updateAmount();
                });
                dialog.show(getActivity().getSupportFragmentManager(), "AmountEditDialog");
            }
        });

        mCategorySpinner = view.findViewById(R.id.transaction_edit_category);
        CategoryAdapter categoryAdapter = new CategoryAdapter(getActivity());
        mCategorySpinner.setAdapter(categoryAdapter);
        mCategorySpinner.setSelection(categoryAdapter.getItemPos(mTransaction.getCategoryId() != null ? mTransaction.getCategoryId() : 0));
        mCategorySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int position, long id) {
                mTransaction.setReceiverId(id > 0 ? (int)id : null);
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {

            }
        });

        mReceiverSpinner = view.findViewById(R.id.transaction_edit_receiver);
        ReceiverAdapter receiverAdapter = new ReceiverAdapter(getActivity());
        mReceiverSpinner.setAdapter(receiverAdapter);
        mReceiverSpinner.setSelection(receiverAdapter.getItemPos(mTransaction.getReceiverId() != null ? mTransaction.getReceiverId() : 0));
        mReceiverSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int position, long id) {
                mTransaction.setReceiverId(id > 0 ? (int)id : null);
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {

            }
        });

        mAccountSpinner = view.findViewById(R.id.transaction_edit_account);
        AccountAdapter accountAdapter = new AccountAdapter(getActivity());
        mAccountSpinner.setAdapter(accountAdapter);
        mAccountSpinner.setSelection(accountAdapter.getItemPos(mTransaction.getAccountId()));
        mAccountSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int position, long id) {
                mTransaction.setAccountId((int)id);
                updateCurrency();
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {

            }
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

        mProjectSpinner = view.findViewById(R.id.transaction_edit_project);
        ProjectAdapter projectAdapter = new ProjectAdapter(getActivity());
        mProjectSpinner.setAdapter(projectAdapter);
        mProjectSpinner.setSelection(projectAdapter.getItemPos(mTransaction.getProjectId() != null ? mTransaction.getProjectId() : 0));
        mProjectSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int position, long id) {
                mTransaction.setProjectId(id > 0 ? (int)id : null);
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {

            }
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

        mContactEditText = view.findViewById(R.id.transaction_edit_contact);
        mContactEditText.setText(mTransaction.getContact());
        mContactEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                mTransaction.setContact(mContactEditText.getText().toString());
            }

            @Override
            public void afterTextChanged(Editable editable) {

            }
        });

        return view;
    }

    private void updateCurrency() {
        mCurrency = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getCurrencyDao()
                .getForAccount(mTransaction.getAccountId());
        updateAmount();
    }

    private void updateAmount() {
        if (mAmountTextView != null) {
            mAmountTextView.setText(mCurrency.amountToText(mTransaction.getAmount()));
        }
    }

    private class AccountAdapter extends BaseAdapter {

        private List<Account> mAccounts;
        private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();

        public AccountAdapter(Context context) {
            mAccounts = MoneyWalletDatabase.getInstance(context)
                    .getAccountDao()
                    .getAll();
            for (Account account : mAccounts) {
                Currency currency = mCurrencies.get(account.getCurrencyId());
                if (currency == null) {
                    currency = MoneyWalletDatabase
                            .getInstance(context)
                            .getCurrencyDao()
                            .get(account.getCurrencyId());
                    mCurrencies.put(account.getCurrencyId(), currency);
                }
            }
        }

        @Override
        public int getCount() {
            return mAccounts.size();
        }

        @Override
        public Object getItem(int i) {
            return mAccounts.get(i);
        }

        @Override
        public long getItemId(int i) {
            return mAccounts.get(i).getId();
        }

        @Override
        public View getView(int position, View view, ViewGroup viewGroup) {
            LayoutInflater layoutInflater = LayoutInflater.from(getActivity());
            View itemView = layoutInflater.inflate(R.layout.item_simple_account, viewGroup, false);
            Account account = mAccounts.get(position);
            ((TextView)itemView.findViewById(R.id.account_simple_name)).setText(account.getName());
            ((TextView)itemView.findViewById(R.id.account_simple_balance)).setText(mCurrencies.get(account.getCurrencyId()).amountToText(account.getBalance() != null ? account.getBalance() : BigDecimal.ZERO));
            return itemView;
        }

        @Override
        public View getDropDownView(int position, View convertView, ViewGroup parent) {
            LayoutInflater layoutInflater = LayoutInflater.from(getActivity());
            View itemView = layoutInflater.inflate(R.layout.list_item_simple_account, parent, false);
            Account account = mAccounts.get(position);
            ((TextView)itemView.findViewById(R.id.account_simple_name)).setText(account.getName());
            ((TextView)itemView.findViewById(R.id.account_simple_balance)).setText(mCurrencies.get(account.getCurrencyId()).amountToText(account.getBalance() != null ? account.getBalance() : BigDecimal.ZERO));
            return itemView;
        }

        public int getItemPos(int id) {
            for (int i = 0; i < mAccounts.size(); ++i) {
                if (mAccounts.get(i).getId() == id)
                    return i;
            }
            return 0;
        }

    }

    private class ReceiverAdapter extends BaseAdapter {

        private List<Receiver> mReceivers;

        public ReceiverAdapter(Context context) {
            mReceivers = MoneyWalletDatabase.getInstance(context)
                    .getReceiverDao()
                    .getAll();
        }

        @Override
        public int getCount() {
            return mReceivers.size() + 1;
        }

        @Override
        public Object getItem(int i) {
            if (i == 0)
                return null;
            return mReceivers.get(i - 1);
        }

        @Override
        public long getItemId(int i) {
            if (i == 0)
                return 0;
            return mReceivers.get(i - 1).getId();
        }

        @Override
        public View getView(int position, View view, ViewGroup viewGroup) {
            if (position == 0) {
                return getEmptyView(false);
            }
            Receiver receiver = mReceivers.get(position - 1);
            TextView textView = new TextView(getActivity());
            textView.setText(receiver.getName());
            return textView;
        }

        @Override
        public View getDropDownView(int position, View convertView, ViewGroup parent) {
            if (position == 0) {
                return getEmptyView(true);
            }
            Receiver receiver = mReceivers.get(position - 1);
            TextView textView = new TextView(getActivity());
            final float scale = getContext().getResources().getDisplayMetrics().density;
            int pixels = (int) (16 * scale + 0.5f);
            textView.setPadding(pixels, pixels, pixels, pixels);
            textView.setText(receiver.getName());
            return textView;
        }

        public View getEmptyView(boolean dropdown) {
            TextView textView = new TextView(getActivity());
            textView.setText(R.string.EmptyText);
            if (dropdown) {
                textView.setHeight(0);
            }
            return textView;
        }

        public int getItemPos(int id) {
            if (id == 0)
                return 0;
            for (int i = 0; i < mReceivers.size(); ++i) {
                if (mReceivers.get(i).getId() == id)
                    return i + 1;
            }
            return 0;
        }

    }

    private class CategoryAdapter extends BaseAdapter {

        private List<Category> mCategories;

        public CategoryAdapter(Context context) {
            mCategories = MoneyWalletDatabase.getInstance(context)
                    .getCategoryDao()
                    .getAll();
        }

        @Override
        public int getCount() {
            return mCategories.size() + 1;
        }

        @Override
        public Object getItem(int i) {
            if (i == 0)
                return null;
            return mCategories.get(i - 1);
        }

        @Override
        public long getItemId(int i) {
            if (i == 0)
                return 0;
            return mCategories.get(i - 1).getId();
        }

        @Override
        public View getView(int position, View view, ViewGroup viewGroup) {
            if (position == 0) {
                return getEmptyView(false);
            }
            Category category = mCategories.get(position - 1);
            TextView textView = new TextView(getActivity());
            textView.setText(category.getFullName());
            return textView;
        }

        @Override
        public View getDropDownView(int position, View convertView, ViewGroup parent) {
            if (position == 0) {
                return getEmptyView(true);
            }
            Category category = mCategories.get(position - 1);
            TextView textView = new TextView(getActivity());
            final float scale = getContext().getResources().getDisplayMetrics().density;
            int pixels = (int) (16 * scale + 0.5f);
            textView.setPadding(pixels, pixels, pixels, pixels);
            textView.setText(category.getFullName());
            return textView;
        }

        public View getEmptyView(boolean dropdown) {
            TextView textView = new TextView(getActivity());
            textView.setText(R.string.EmptyText);
            if (dropdown) {
                textView.setHeight(0);
            }
            return textView;
        }

        public int getItemPos(int id) {
            if (id == 0)
                return 0;
            for (int i = 0; i < mCategories.size(); ++i) {
                if (mCategories.get(i).getId() == id)
                    return i + 1;
            }
            return 0;
        }

    }

    private class ProjectAdapter extends BaseAdapter {

        private List<Project> mProjects;

        public ProjectAdapter(Context context) {
            mProjects = MoneyWalletDatabase.getInstance(context)
                    .getProjectDao()
                    .getAll();
        }

        @Override
        public int getCount() {
            return mProjects.size() + 1;
        }

        @Override
        public Object getItem(int i) {
            if (i == 0)
                return null;
            return mProjects.get(i - 1);
        }

        @Override
        public long getItemId(int i) {
            if (i == 0)
                return 0;
            return mProjects.get(i - 1).getId();
        }

        @Override
        public View getView(int position, View view, ViewGroup viewGroup) {
            if (position == 0) {
                return getEmptyView(false);
            }
            Project project = mProjects.get(position - 1);
            TextView textView = new TextView(getActivity());
            textView.setText(project.getFullName());
            return textView;
        }

        @Override
        public View getDropDownView(int position, View convertView, ViewGroup parent) {
            if (position == 0) {
                return getEmptyView(true);
            }
            Project project = mProjects.get(position - 1);
            TextView textView = new TextView(getActivity());
            final float scale = getContext().getResources().getDisplayMetrics().density;
            int pixels = (int) (16 * scale + 0.5f);
            textView.setPadding(pixels, pixels, pixels, pixels);
            textView.setText(project.getFullName());
            return textView;
        }

        public View getEmptyView(boolean dropdown) {
            TextView textView = new TextView(getActivity());
            textView.setText(R.string.EmptyText);
            if (dropdown) {
                textView.setHeight(0);
            }
            return textView;
        }

        public int getItemPos(int id) {
            if (id == 0)
                return 0;
            for (int i = 0; i < mProjects.size(); ++i) {
                if (mProjects.get(i).getId() == id)
                    return i + 1;
            }
            return 0;
        }

    }

}
