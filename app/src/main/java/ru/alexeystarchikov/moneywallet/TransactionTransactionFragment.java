package ru.alexeystarchikov.moneywallet;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ContentResolver;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.provider.ContactsContract;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Switch;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputEditText;

import java.math.BigDecimal;
import java.math.MathContext;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatAutoCompleteTextView;
import androidx.core.app.ActivityCompat;

import io.reactivex.Single;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dialogs.AccountSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.CategorySelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.CurrencyTransferDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ProjectSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ReceiverSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.ScheduleType;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxView;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper;

public class TransactionTransactionFragment extends TransactionFragmentBase
        implements TransactionUseLocation, TransactionPrepare {

    public static TransactionTransactionFragment newInstance(int transactionId, boolean scheduleMode,
                                                             boolean duplicate, Date date, BigDecimal amount,
                                                             Integer accountId,
                                                             boolean execute) {
        TransactionTransactionFragment fragment = new TransactionTransactionFragment();
        Bundle args = new Bundle();
        args.putInt(TransactionFragment.ARG_TRANSACTION_ID, transactionId);
        args.putBoolean(TransactionFragment.ARG_SCHEDULE_FLAG, scheduleMode);
        args.putBoolean(TransactionFragment.ARG_DUPLICATE, duplicate);
        if (date != null) {
            args.putSerializable(TransactionFragment.ARG_DATE, date);
        }
        if (amount != null) {
            args.putSerializable(TransactionFragment.ARG_AMOUNT, amount);
        }
        if (accountId != null) {
            args.putInt(TransactionFragment.ARG_ACCOUNT_ID, accountId);
        }
        args.putBoolean(TransactionFragment.ARG_EDIT_AND_EXECUTE, execute);
        fragment.setArguments(args);
        return fragment;
    }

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
    private static final String FIELD_ACCOUNT_CHANGED = "ACCOUNT_CHANGED";
    private static final String FIELD_HAS_SPLITS = "HAS_SPLITS";

    public interface TransactionListener {
        void onResetSplits();

        void onAmountChanged(BigDecimal amount);

        void onUseLocation(boolean useLocation);

        void onDateChanged(Date date);

        void onSetSplits(List<Split> splits);

        void onAccountChanged(Account account);

        void onChanged();
    }

    private TransactionListener mTransactionListener;
    private int mTransactionId;
    private boolean mEditMode;
    private boolean mScheduleMode;
    private boolean mEditAndExecute;
    private Transaction mTransaction;
    private Integer mOtherAccountId;
    private BigDecimal mOtherAmount = BigDecimal.ZERO;
    private boolean mHasSplits;
    private boolean mAccountChanged;

    void setTransactionListener(TransactionListener listener) {
        mTransactionListener = listener;
    }

    private void raiseResetSplits() {
        if (mTransactionListener != null) {
            mTransactionListener.onResetSplits();
        }
    }

    private void raiseAmountChanged(BigDecimal amount) {
        if (mTransactionListener != null) {
            mTransactionListener.onAmountChanged(amount);
        }
    }

    private void raiseUseLocation(boolean useLocation) {
        if (mTransactionListener != null) {
            mTransactionListener.onUseLocation(useLocation);
        }
    }

    private void raiseDateChanged(Date date) {
        if (mTransactionListener != null) {
            mTransactionListener.onDateChanged(date);
        }
    }

    private void raiseSetSplits(List<Split> splits) {
        if (mTransactionListener != null) {
            mTransactionListener.onSetSplits(splits);
        }
    }

    private void raiseAccountChanged(Account account) {
        if (mTransactionListener != null) {
            mTransactionListener.onAccountChanged(account);
        }
    }

    private void raiseChanged() {
        if (mTransactionListener != null) {
            mTransactionListener.onChanged();
        }
    }

    private static final int CONTACTS_PERMISSION_REQUEST = 1;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getContext() == null || getActivity() == null)
            return;

        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getActivity());
        boolean hasContacts = ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED;
        if (hasContacts) {
            createContactsAdapter();
        } else if (!preferences.getBoolean("asked_for_contact_permissions", false)) {
            preferences.edit().putBoolean("asked_for_contact_permissions", true).apply();
            requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, CONTACTS_PERMISSION_REQUEST);
        }

        boolean duplicate = false;
        if (getArguments() != null) {
            Bundle arguments = getArguments();
            mTransactionId = arguments.getInt(TransactionFragment.ARG_TRANSACTION_ID, 0);
            mScheduleMode = arguments.getBoolean(TransactionFragment.ARG_SCHEDULE_FLAG, false);
            duplicate = arguments.getBoolean(TransactionFragment.ARG_DUPLICATE, false);
            mEditAndExecute = arguments.getBoolean(TransactionFragment.ARG_EDIT_AND_EXECUTE, false);
        }
        if (mTransactionId > 0) {
            mEditMode = !duplicate;
            if (!mScheduleMode) {
                mTransaction = mDatabase.getTransactionDao().get(mTransactionId);
                if (mTransaction == null && getActivity() != null) {
                    getActivity().onBackPressed();
                }
                mHasSplits = mDatabase.getTransactionDao().hasSplits(mTransactionId);
                if (mTransaction.getOtherTransactionId() != null) {
                    Transaction otherTransaction = mDatabase.getTransactionDao().get(mTransaction.getOtherTransactionId());
                    if (otherTransaction != null) {
                        mOtherAccountId = otherTransaction.getAccountId();
                    } else {
                        mOtherAccountId = mDatabase.getAccountDao().all().get(0).getId();
                    }
                }
            } else {
                ScheduledTransaction scheduledTransaction = mDatabase.getScheduledTransactionDao().get(mTransactionId);
                mTransaction = new Transaction();
                if (!mEditAndExecute) {
                    mTransaction.setId(mTransactionId);
                }
                mTransaction.setReceiverId(scheduledTransaction.getReceiverId());
                mTransaction.setDate(mEditAndExecute
                        ? Calendar.getInstance().getTime()
                        : scheduledTransaction.getDate());
                mTransaction.setAccountId(scheduledTransaction.getAccountId());
                mTransaction.setAmount(scheduledTransaction.getAmount());
                mTransaction.setCategoryId(scheduledTransaction.getCategoryId());
                mTransaction.setProjectId(scheduledTransaction.getProjectId());
                mTransaction.setConfirmed(scheduledTransaction.isConfirmed());
                if (scheduledTransaction.isGenerateNumber()) {
                    mTransaction.setNumber(String.format(Locale.getDefault(), "%d", getNextNumber()));
                }
                mTransaction.setMemo(mEditAndExecute
                        ? MemoTemplatesHelper.processTemplates(getContext(), scheduledTransaction.getMemo(), mTransaction.getDate())
                        : scheduledTransaction.getMemo());
                mTransaction.setContact(scheduledTransaction.getContact());
                mTransaction.setOtherTransactionId(scheduledTransaction.getOtherTransactionId());
                mHasSplits = mDatabase.getScheduledTransactionDao().hasSplits(mTransactionId);
                if (scheduledTransaction.getOtherTransactionId() != null) {
                    mOtherAccountId = mDatabase.getScheduledTransactionDao().get(scheduledTransaction.getOtherTransactionId()).getAccountId();
                }
            }
            if (duplicate && savedInstanceState == null) {
                mTransaction.setDate(Calendar.getInstance().getTime());
                mTransaction.setNumber(null);
                mTransaction.setId(0);
                mTransaction.setConfirmed(false);
                mTransactionId = 0;
            }
        } else {
            mTransaction = new Transaction();
            mOtherAccountId = null;
            int accountId;
            if (getArguments().containsKey(TransactionFragment.ARG_ACCOUNT_ID)) {
                accountId = getArguments().getInt(TransactionFragment.ARG_ACCOUNT_ID);
            } else {
                accountId = PreferencesHelper.getLastUsedAccountId(preferences, mDatabase);
            }
            if (accountId > 0) {
                mTransaction.setAccountId(mDatabase.getAccountDao().get(accountId).getId());
            } else {
                List<Account> accounts = mDatabase.getAccountDao().all();
                if (!accounts.isEmpty()) {
                    mTransaction.setAccountId(accounts.get(0).getId());
                } else {
                    new AlertDialog.Builder(getContext())
                            .setTitle(R.string.transaction_editor_no_accounts_title)
                            .setMessage(R.string.transaction_editor_no_accounts_message)
                            .setNeutralButton(R.string.dialog_ok, ((dialog, which) -> getActivity().onBackPressed()))
                            .show();
                }
            }
            mHasSplits = false;
            if (getArguments() != null) {
                if (getArguments().containsKey(TransactionFragment.ARG_DATE)) {
                    mTransaction.setDate((Date) getArguments().getSerializable(TransactionFragment.ARG_DATE));
                    raiseChanged();
                }
                if (getArguments().containsKey(TransactionFragment.ARG_AMOUNT)) {
                    mTransaction.setAmount((BigDecimal) getArguments().getSerializable(TransactionFragment.ARG_AMOUNT));
                    raiseAmountChanged(mTransaction.getAmount());
                    raiseChanged();
                }
            }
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
                mTransaction.setDate((Date) savedInstanceState.getSerializable(FIELD_DATE_TIME));
            }
            if (savedInstanceState.containsKey(FIELD_AMOUNT)) {
                mTransaction.setAmount((BigDecimal) savedInstanceState.getSerializable(FIELD_AMOUNT));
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
            if (savedInstanceState.containsKey(FIELD_ACCOUNT_CHANGED)) {
                mAccountChanged = savedInstanceState.getBoolean(FIELD_ACCOUNT_CHANGED);
            }
            mHasSplits = savedInstanceState.getBoolean(FIELD_HAS_SPLITS, false);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == CONTACTS_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                createContactsAdapter();
            }
        } else {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        }
    }

    private void createContactsAdapter() {
        if (getContext() == null)
            return;

        mContactAdapter = new ArrayAdapter<>(
                getContext(),
                android.R.layout.simple_dropdown_item_1line,
                getContactList()
        );
        if (mContactTextView != null) {
            mContactTextView.setAdapter(mContactAdapter);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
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
        if (mTransactionId == 0) {
            outState.putBoolean(FIELD_USE_LOCATION, mUseLocationSwitch.isChecked());
        }
        outState.putBoolean(FIELD_ACCOUNT_CHANGED, mAccountChanged);
        outState.putBoolean(FIELD_HAS_SPLITS, mHasSplits);
    }

    private Currency mCurrency;
    private TextView mDateTextView;
    private TextView mTimeTextView;
    private Button mAmountButton;
    private Button mCategoryButton;
    private Button mReceiverButton;
    private Button mAccountButton;
    private TextView mAccountBalanceTextView;
    private Switch mUseLocationSwitch;
    private TextInputEditText mMemoEditText;
    private Button mProjectButton;
    private TextInputEditText mNumberEditText;
    private AppCompatAutoCompleteTextView mContactTextView;
    private ArrayAdapter<String> mContactAdapter;
    private CompositeDisposable mDisposable = new CompositeDisposable();

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_transaction_transaction, container, false);

//        DisplayMetrics metrics = getContext().getResources().getDisplayMetrics();
//        lp.setMargins(0, 0, 0,
//                (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 80, getResources().getDisplayMetrics()));

        updateCurrency();

        if (getContext() != null && getActivity() != null && getFragmentManager() != null) {
            DateFormat dateFormat = android.text.format.DateFormat.getDateFormat(getActivity().getApplicationContext());
            mDateTextView = view.findViewById(R.id.transaction_edit_date);
            mDateTextView.setText(dateFormat.format(mTransaction.getDate()));
//            mDateTextView.setText(DateFormat.getDateInstance().format(mTransaction.getDate()));
            mDateTextView.setClickable(true);
            View.OnClickListener dateListener = v -> {
                Calendar calendar = Calendar.getInstance();
                calendar.setTime(mTransaction.getDate());
                DatePickerDialog datePickerDialog = new DatePickerDialog(getContext(),
                        (datePicker, year, month, dayOfMonth) -> {
                            Calendar calendar1 = Calendar.getInstance();
                            calendar1.setTime(mTransaction.getDate());
                            calendar1.set(Calendar.YEAR, year);
                            calendar1.set(Calendar.MONTH, month);
                            calendar1.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                            mTransaction.setDate(calendar1.getTime());
                            mDateTextView.setText(dateFormat.format(mTransaction.getDate()));
//                            mDateTextView.setText(DateFormat.getDateInstance().format(mTransaction.getDate()));
                            raiseDateChanged(mTransaction.getDate());
                            raiseChanged();
                        },
                        calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)
                );
                datePickerDialog.show();
            };
            mDateTextView.setOnClickListener(dateListener);
            mDateTextView.setOnTouchListener((v, motionEvent) -> {
                final int DRAWABLE_LEFT = 0;
//                final int DRAWABLE_TOP = 1;
//                final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;

                final Drawable[] drawables = mDateTextView.getCompoundDrawables();
                if (drawables.length > 0 && motionEvent.getAction() == MotionEvent.ACTION_UP) {
                    if (motionEvent.getX() <= drawables[DRAWABLE_LEFT].getBounds().width()) {
                        dateListener.onClick(mDateTextView);
                        return true;
                    }
                }
                return false;
            });

            mTimeTextView = view.findViewById(R.id.transaction_edit_time);
            DateFormat timeFormat = android.text.format.DateFormat.getTimeFormat(getActivity().getApplicationContext());
            mTimeTextView.setText(timeFormat.format(mTransaction.getDate()));
//            mTimeTextView.setText(DateFormat.getTimeInstance(DateFormat.SHORT).format(mTransaction.getDate()));
            mTimeTextView.setClickable(true);
            View.OnClickListener timeListener = v -> {
                Calendar calendar = Calendar.getInstance();
                calendar.setTime(mTransaction.getDate());
                TimePickerDialog timePickerDialog = new TimePickerDialog(getContext(),
                        (timePicker, hourOfDay, minute) -> {
                            Calendar calendar12 = Calendar.getInstance();
                            calendar12.setTime(mTransaction.getDate());
                            calendar12.set(Calendar.HOUR_OF_DAY, hourOfDay);
                            calendar12.set(Calendar.MINUTE, minute);
                            mTransaction.setDate(calendar12.getTime());
                            mTimeTextView.setText(timeFormat.format(mTransaction.getDate()));
//                            mTimeTextView.setText(DateFormat.getTimeInstance(DateFormat.SHORT).format(mTransaction.getDate()));
                            raiseDateChanged(mTransaction.getDate());
                            raiseChanged();
                        },
                        calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE),
                        android.text.format.DateFormat.is24HourFormat(getContext())
                );
                timePickerDialog.show();
            };
            mTimeTextView.setOnClickListener(timeListener);
            mTimeTextView.setOnTouchListener((v, motionEvent) -> {
                final int DRAWABLE_LEFT = 0;
//                final int DRAWABLE_TOP = 1;
//                final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;

                final Drawable[] drawables = mTimeTextView.getCompoundDrawables();
                if (drawables.length > 0 && motionEvent.getAction() == MotionEvent.ACTION_UP) {
                    if (motionEvent.getX() <= drawables[DRAWABLE_LEFT].getBounds().width()) {
                        timeListener.onClick(mTimeTextView);
                        return true;
                    }
                }
                return false;
            });

            mAmountButton = view.findViewById(R.id.transaction_edit_amount);
            mAmountButton.setOnClickListener(v -> {
                Category category = mTransaction.getCategoryId() != null ?
                        mDatabase.getCategoryDao().get(mTransaction.getCategoryId()) :
                        null;
                boolean negative;
                if (mTransaction.getAmount().compareTo(BigDecimal.ZERO) == 0) {
                    negative = category == null || !category.isIncome();
                } else {
                    negative = mTransaction.getAmount().compareTo(BigDecimal.ZERO) < 0;
                }
                AmountDialogFragment dialog = AmountDialogFragment.newInstance(mTransaction.getAmount(), mCurrency, negative);
                dialog.setAmountDialogListener(amount -> {
                    if (mTransaction.getAmount().compareTo(amount) != 0) {
                        mTransaction.setAmount(amount);
                        raiseAmountChanged(amount);
                        updateAmount();
                        raiseChanged();
                    }
                });
                dialog.show(getActivity().getSupportFragmentManager(), "AmountEditDialog");
            });

            mCategoryButton = view.findViewById(R.id.transaction_edit_category);
            if (mTransaction.getCategoryId() != null) {
                mCategoryButton.setText(mDatabase.getCategoryDao().get(mTransaction.getCategoryId()).getFullName());
            } else if (mHasSplits) {
                mCategoryButton.setText(R.string.has_splits_text);
            } else if (mTransaction.getOtherTransactionId() != null) {
                Account account = mDatabase.getAccountDao().get(mOtherAccountId);
                mCategoryButton.setText(String.format("[%s]", account.getName()));
            } else {
                mCategoryButton.setText(R.string.EmptyText);
            }
            mCategoryButton.setOnClickListener(v -> {
                if (mHasSplits) {
                    new AlertDialog.Builder(getContext())
                            .setMessage(R.string.splits_reset_ask)
                            .setPositiveButton(R.string.dialog_yes, (d, w) -> {
                                raiseResetSplits();
                                selectCategory();
                            })
                            .setNegativeButton(R.string.dialog_no, (d, w) -> {
                            })
                            .show();
                } else {
                    selectCategory();
                }
            });
            view.findViewById(R.id.transaction_edit_category_clear).setOnClickListener(v -> {
                if (mHasSplits) {
                    new AlertDialog.Builder(getContext())
                            .setMessage(R.string.splits_reset_ask)
                            .setPositiveButton(R.string.dialog_yes, (d, w) -> {
                                mTransaction.setCategoryId(null);
                                raiseResetSplits();
                                raiseChanged();
                            })
                            .setNegativeButton(R.string.dialog_no, (d, w) -> {
                            })
                            .show();
                } else {
                    mCategoryButton.setText(R.string.EmptyText);
                    mTransaction.setCategoryId(null);
                }
                mTransaction.setOtherTransactionId(null);
                mOtherAccountId = null;
            });

            mReceiverButton = view.findViewById(R.id.transaction_edit_receiver);
            if (mTransaction.getReceiverId() != null) {
                mReceiverButton.setText(
                        mDatabase.getReceiverDao().get(mTransaction.getReceiverId()).getName()
                );
            } else {
                mReceiverButton.setText(R.string.EmptyText);
            }
            mReceiverButton.setOnClickListener(v -> {
                ReceiverSelectionDialogFragment fragment =
                        ReceiverSelectionDialogFragment.newInstance(mTransaction.getReceiverId());
                fragment.setOnReceiverSelectionDialogListener(receiver -> {
                    mReceiverButton.setText(receiver.getName());
                    Integer id = mTransaction.getReceiverId();
                    raiseChanged();
                    mTransaction.setReceiverId(receiver.getId());
                    if (id == null && mTransactionId == 0 && !mScheduleMode) {
                        Transaction transaction = mDatabase.getTransactionDao().getLatestTransactionForReceiver(receiver.getId());
                        if (transaction != null) {
                            //Account
                            if (!mAccountChanged) {
                                Account account = mDatabase.getAccountDao().get(transaction.getAccountId());
                                if (mTransaction.getAccountId() != account.getId()) {
                                    mNumberEditText.setText("");
                                }
                                mAccountButton.setText(account.getName());
                                mTransaction.setAccountId(account.getId());
                                raiseAccountChanged(account);
                                updateCurrency();
                                raiseChanged();
                            }
                            //Amount
                            if (mTransaction.getAmount().compareTo(BigDecimal.ZERO) == 0) {
                                mTransaction.setAmount(transaction.getAmount());
                                raiseAmountChanged(transaction.getAmount());
                                updateAmount();
                                raiseChanged();
                            }

                            boolean interrupt = mTransaction.getCategoryId() != null || mOtherAccountId != null || mTransaction.getProjectId() != null || (mTransaction.getContact() != null && !StringUtils.isEmpty(mTransaction.getContact())) || (mTransaction.getMemo() != null && !StringUtils.isEmpty(mTransaction.getMemo()));
                            if (!interrupt) {
                                if (!mHasSplits) {
                                    //Category
                                    if (transaction.getCategoryId() != null && mTransaction.getCategoryId() == null) {
                                        Category category = mDatabase.getCategoryDao().get(transaction.getCategoryId());
                                        mCategoryButton.setText(category.getFullName());
                                        mTransaction.setCategoryId(category.getId());
                                        mOtherAccountId = null;
                                        if (PreferenceManager.getDefaultSharedPreferences(getContext())
                                                .getBoolean("auto_correct_amount", true)) {
                                            if (category.isIncome()) {
                                                mTransaction.setAmount(mTransaction.getAmount().abs());
                                            } else {
                                                mTransaction.setAmount(mTransaction.getAmount().abs().negate());
                                            }
                                            raiseChanged();
                                            updateAmount();
                                        }
                                    } else if (transaction.getOtherTransactionId() != null && mOtherAccountId == null) {
                                        Transaction otherTransaction = mDatabase.getTransactionDao().get(transaction.getOtherTransactionId());
                                        Account account = mDatabase.getAccountDao().get(otherTransaction.getAccountId());
                                        mCategoryButton.setText(String.format("[%s]", account.getName()));
                                        mTransaction.setCategoryId(null);
                                        mOtherAccountId = account.getId();
                                        raiseChanged();
                                    }
                                    //Project
                                    if (mTransaction.getProjectId() == null && transaction.getProjectId() != null) {
                                        Project project = mDatabase.getProjectDao().get(transaction.getProjectId());
                                        mProjectButton.setText(project.getFullName());
                                        mTransaction.setProjectId(project.getId());
                                        raiseChanged();
                                    }
                                    //Splits
                                    List<Split> splits = mDatabase.getTransactionDao().getSplits(transaction.getId());
                                    if (!splits.isEmpty()) {
                                        raiseSetSplits(splits);
                                        setHasSplits(true);
                                    }
                                }
                                //Memo
                                if (transaction.getMemo() != null && !StringUtils.isEmpty(transaction.getMemo())) {
                                    String memo = transaction.getMemo().trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n");
                                    mMemoEditText.setText(memo);
                                    mTransaction.setMemo(memo);
                                    raiseChanged();
                                }
                                //Contact
                                if (transaction.getContact() != null && !StringUtils.isEmpty(transaction.getContact())) {
                                    mContactTextView.setText(transaction.getContact());
                                    mTransaction.setContact(transaction.getContact());
                                    raiseChanged();
                                }
                            }
                        }
                    }
                });
                fragment.show(getFragmentManager(), "Receiver");
            });
            view.findViewById(R.id.transaction_edit_receiver_clear).setOnClickListener(v -> {
                if (mTransaction.getReceiverId() != null) {
                    mReceiverButton.setText(R.string.EmptyText);
                    mTransaction.setReceiverId(null);
                    raiseChanged();
                }
            });

            mAccountButton = view.findViewById(R.id.transaction_edit_account);
            Account accountModel = mDatabase.getAccountDao().get(mTransaction.getAccountId());
            if (accountModel.getBalance() == null) {
                accountModel.setBalance(BigDecimal.valueOf(
                        mDatabase.getAccountDao().getBalance(mTransaction.getAccountId())
                ));
                mDatabase.getAccountDao().update(accountModel);
            }
            mAccountButton.setText(accountModel.getName());
            mAccountBalanceTextView = view.findViewById(R.id.transaction_edit_account_header_balance);
            mAccountBalanceTextView.setText(mCurrency.amountToText(accountModel.getBalance()));
            mDisposable.add(RxView.clickEvents(mAccountButton)
                    .subscribe(v -> mDisposable.add(AccountSelectionDialogFragment.select(getFragmentManager(), mTransaction.getAccountId())
                            .subscribe(account ->
                            {
                                if (mTransaction.getAccountId() != account.getId()) {
                                    mNumberEditText.setText(null);
                                }
                                mTransaction.setAccountId(account.getId());
                                updateCurrency();
                                mAccountButton.setText(account.getName());
                                //updating last used account
                                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext().getApplicationContext());
                                preferences.edit().putInt(PreferencesHelper.LAST_USED_ACCOUNT_ID, account.getId()).apply();
                                mAccountChanged = true;
                                raiseAccountChanged(account);
                                raiseChanged();
                            }))));

            CheckBox confirmationCheckBox = view.findViewById(R.id.transaction_edit_confirmation);
            confirmationCheckBox.setChecked(mTransaction.isConfirmed());
            confirmationCheckBox.setOnCheckedChangeListener((checkBox, checked) -> {
                if (mTransaction.isConfirmed() != checked) {
                    mTransaction.setConfirmed(checked);
                    raiseChanged();
                }
            });

            mUseLocationSwitch = view.findViewById(R.id.transaction_edit_use_location);
            mUseLocationSwitch.setVisibility((mScheduleMode || mTransactionId > 0) && !mEditAndExecute ? View.GONE : View.VISIBLE);
            if (savedInstanceState != null && savedInstanceState.containsKey(FIELD_USE_LOCATION)) {
                mUseLocationSwitch.setChecked(savedInstanceState.getBoolean(FIELD_USE_LOCATION));
            }
            mUseLocationSwitch.setChecked(PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean("default_location_usage", true));
            mUseLocationSwitch.setOnCheckedChangeListener((compoundButton, state) -> raiseUseLocation(state));

            mMemoEditText = view.findViewById(R.id.transaction_edit_memo);
            String memo = mTransaction.getMemo() != null ? mTransaction.getMemo().trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n") : "";
            mMemoEditText.setText(memo);
            mDisposable.add(RxTextView.textChanges(mMemoEditText).distinctUntilChanged().subscribe(text -> {
                if (StringUtils.textChanged(mTransaction.getMemo(), text)) {
                    mTransaction.setMemo(text);
                    raiseChanged();
                }
            }));

            mProjectButton = view.findViewById(R.id.transaction_edit_project);
            if (mTransaction.getProjectId() != null) {
                mProjectButton.setText(mDatabase.getProjectDao().get(mTransaction.getProjectId()).getFullName());
            } else if (mHasSplits) {
                mProjectButton.setText(R.string.has_splits_text);
            } else {
                mProjectButton.setText(R.string.EmptyText);
            }
            mProjectButton.setOnClickListener(v -> {
                if (mHasSplits) {
                    new AlertDialog.Builder(getContext())
                            .setMessage(R.string.splits_reset_ask)
                            .setPositiveButton(R.string.dialog_yes, (d, w) -> {
                                raiseResetSplits();
                                selectProject();
                            })
                            .setNegativeButton(R.string.dialog_no, (d, w) -> {
                            })
                            .show();
                } else {
                    selectProject();
                }
            });
            view.findViewById(R.id.transaction_edit_project_clear).setOnClickListener(v -> {
                if (mHasSplits) {
                    new AlertDialog.Builder(getContext())
                            .setMessage(R.string.splits_reset_ask)
                            .setPositiveButton(R.string.dialog_yes, (d, w) -> {
                                mTransaction.setProjectId(null);
                                raiseResetSplits();
                                raiseChanged();
                            })
                            .setNegativeButton(R.string.dialog_no, (d, w) -> {
                            })
                            .show();
                } else {
                    mProjectButton.setText(R.string.EmptyText);
                    mTransaction.setProjectId(null);
                }
            });

            mNumberEditText = view.findViewById(R.id.transaction_edit_number);
            mNumberEditText.setText(mTransaction.getNumber());
            mDisposable.add(RxTextView.textChanges(mNumberEditText).distinctUntilChanged().subscribe(text -> {
                if (StringUtils.textChanged(mTransaction.getNumber(), text)) {
                    mTransaction.setNumber(text);
                    raiseChanged();
                }
            }));
            mNumberEditText.setOnTouchListener((v, event) -> {
                //final int DRAWABLE_LEFT = 0;
                //final int DRAWABLE_TOP = 1;
                final int DRAWABLE_RIGHT = 2;
                //final int DRAWABLE_BOTTOM = 3;

                if (event.getAction() == MotionEvent.ACTION_UP) {
                    if (event.getRawX() >= (mNumberEditText.getRight() - mNumberEditText.getCompoundDrawables()[DRAWABLE_RIGHT].getBounds().width())) {
                        // your action here
                        mNumberEditText.setText(String.format(Locale.getDefault(), "%d", getNextNumber()));

                        return true;
                    }
                }
                return v.performClick();
            });

            mContactTextView = view.findViewById(R.id.transaction_edit_contact);
            mContactTextView.setText(mTransaction.getContact());
            mDisposable.add(RxTextView.textChanges(mContactTextView).distinctUntilChanged().subscribe(text -> {
                if (StringUtils.textChanged(mTransaction.getContact(), text)) {
                    mTransaction.setContact(text);
                    raiseChanged();
                }
            }));
            if (mContactAdapter != null) {
                mContactTextView.setAdapter(mContactAdapter);
            }
        }

        updateAmount();

        return view;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mDisposable.dispose();
    }

    private int getNextNumber() {
        String numberText = mDatabase.getTransactionDao().getLatestNumber(mTransaction.getAccountId());
        int number = 1;
        if (numberText != null && !StringUtils.isEmpty(numberText)) {
            try {
                number = Integer.parseInt(numberText) + 1;
            } catch (NumberFormatException ignored) {
            }
        }
        return number;
    }

    private void selectCategory() {
        if (getFragmentManager() != null) {
            CategorySelectionDialogFragment fragment =
                    CategorySelectionDialogFragment.newInstance(
                            mTransaction.getCategoryId(),
                            mOtherAccountId,
                            true
                    );
            fragment.setOnCategorySelectionDialogListener(new CategorySelectionDialogFragment.CategorySelectionDialogListener() {
                @Override
                public void onCategorySelected(Category category) {
                    mCategoryButton.setText(category.getFullName());
                    mTransaction.setCategoryId(category.getId());
                    mTransaction.setOtherTransactionId(null);
                    mOtherAccountId = null;
                    SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
                    if (preferences.getBoolean("auto_correct_amount", true)) {
                        if (category.isIncome()) {
                            mTransaction.setAmount(mTransaction.getAmount().abs());
                        } else {
                            mTransaction.setAmount(mTransaction.getAmount().abs().negate());
                        }
                        updateAmount();
                    }
                    raiseChanged();
                }

                @Override
                public void onAccountSelected(Account account) {
                    mCategoryButton.setText(String.format("[%s]", account.getName()));
                    mTransaction.setCategoryId(null);
                    mOtherAccountId = account.getId();
                    raiseChanged();
                }
            });
            fragment.show(getFragmentManager(), "Category");
        }
    }

    private void selectProject() {
        if (getFragmentManager() != null) {
            ProjectSelectionDialogFragment fragment =
                    ProjectSelectionDialogFragment.newInstance(mTransaction.getProjectId());
            fragment.setOnProjectSelectionDialogListener(project -> {
                mProjectButton.setText(project.getFullName());
                mTransaction.setProjectId(project.getId());
                raiseChanged();
            });
            fragment.show(getFragmentManager(), "Project");
        }
    }

    private List<String> getContactList() {
        List<String> contacts = new ArrayList<>();
        if (getActivity() != null) {
            ContentResolver cr = getActivity().getContentResolver();
            Cursor cur = cr.query(ContactsContract.Contacts.CONTENT_URI,
                    null, null, null, null);

            if ((cur != null ? cur.getCount() : 0) > 0) {
                while (cur.moveToNext()) {
//                String id = cur.getString(
//                        cur.getColumnIndex(ContactsContract.Contacts._ID));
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
            if (cur != null) {
                cur.close();
            }
        }
        return contacts;
    }

    private void updateCurrency() {
        if (getContext() != null) {
            mCurrency = mDatabase.getCurrencyDao().getForAccount(mTransaction.getAccountId());
        }
        updateAmount();
    }

    private void updateAmount() {
        if (mAmountButton != null) {
            mAmountButton.setText(mCurrency.amountToText(mTransaction.getAmount()));
        }
        if (mAccountBalanceTextView != null) {
            mAccountBalanceTextView.setText(mCurrency.amountToText(BigDecimal.valueOf(
                    mDatabase.getAccountDao().getBalance(mTransaction.getAccountId())
            )));
        }
    }

    public void setHasSplits(boolean hasSplits) {
        mHasSplits = hasSplits;
        mTransaction.setCategoryId(null);
        mTransaction.setProjectId(null);
        String text = getString(mHasSplits ? R.string.has_splits_text : R.string.EmptyText);
        mCategoryButton.setText(text);
        mProjectButton.setText(text);
    }

    @Override
    public boolean canSave() {
        return mTransaction != null && mTransaction.getAmount().compareTo(BigDecimal.ZERO) != 0;
    }

    @Override
    public int saveTransaction(int transactionId) {
        if (getContext() != null) {
            if (!mScheduleMode || mEditAndExecute) {
                saveTransaction();
            } else {
                saveScheduledTransaction();
            }
        }

        return mTransactionId;
    }

    @Override
    public boolean useLocation() {
        if (mEditAndExecute) {
            return mUseLocationSwitch.isChecked();
        }
        return !mScheduleMode && (mUseLocationSwitch.isChecked() || mEditMode);
    }

    @Override
    public Single<Boolean> prepare() {
        if (getContext() == null || mTransaction == null || mTransaction.getAmount() == null)
            return Single.never();

        return Single.create(s -> {
            //Checking for currency transfer
            if (mOtherAccountId != null) {
                Currency otherCurrency = mDatabase.getCurrencyDao().getForAccount(mOtherAccountId);
                if (mCurrency.getId() != otherCurrency.getId()) {
                    mDisposable.add(
                            CurrencyTransferDialogFragment.transfer(getFragmentManager(), mTransaction.getAmount(), mCurrency.getId(), otherCurrency.getId())
                                    .subscribe(
                                            x -> {
                                                mOtherAmount = x;
                                                s.onSuccess(true);
                                            },
                                            error -> s.onSuccess(false)));

//                    @SuppressLint("InflateParams") View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_currency_transfer, null, false);
//                    TextView textView = view.findViewById(R.id.currency_from);
//                    textView.setText(String.format("%s, %s", mCurrency.getName(), mCurrency.getSuffix()));
//                    textView = view.findViewById(R.id.currency_dest);
//                    textView.setText(String.format("%s, %s", otherCurrency.getName(), otherCurrency.getSuffix()));
//                    textView = view.findViewById(R.id.current_date);
//                    textView.setText(SimpleDateFormat.getDateTimeInstance().format(Calendar.getInstance(Locale.getDefault()).getTime()));
//                    textView = view.findViewById(R.id.dest_currency_one);
//                    textView.setText(otherCurrency.getISOCode());
//                    textView = view.findViewById(R.id.source_currency_one);
//                    textView.setText(mCurrency.getISOCode());
//                    textView = view.findViewById(R.id.source_currency_many);
//                    textView.setText(mCurrency.getISOCode());
//                    textView = view.findViewById(R.id.dest_currency_many);
//                    textView.setText(otherCurrency.getISOCode());
//                    textView = view.findViewById(R.id.source_amount_source_currency);
//                    String format = "%." + Math.max(mCurrency.getDigits(), 1) * 2 + "f";
//                    textView.setText(String.format(format, mTransaction.getAmount().abs().doubleValue()));
//
//                    CompositeDisposable compositeDisposable = new CompositeDisposable();
//
//                    TextInputEditText rateEdit = view.findViewById(R.id.dest_amount_source_currency);
//                    TextInputEditText amountEdit = view.findViewById(R.id.dest_amount_dest_currency);
//                    format = "%." + Math.max(mCurrency.getDigits(), 1) * 2 + "f";
//                    double conversionRate = mDatabase.getCurrencyDao().getRate(otherCurrency.getId()).getRate();
//                    if (!mCurrency.isMain()) {
//                        conversionRate = conversionRate / mDatabase.getCurrencyDao().getRate(mCurrency.getId()).getRate();
//                    }
//                    rateEdit.setText(String.format(Locale.getDefault(), format, conversionRate));
//                    format = "%." + Math.max(otherCurrency.getDigits(), 1) * 2 + "f";
//
//                    mOtherAmount = mTransaction.getAmount().divide(BigDecimal.valueOf(conversionRate), MathContext.DECIMAL128);
//                    amountEdit.setText(String.format(Locale.getDefault(), format, mOtherAmount.abs().doubleValue()));
//
//                    AlertDialog dialog = new AlertDialog.Builder(getContext())
//                            .setView(view)
//                            .setTitle(R.string.currency_transfer)
//                            .setPositiveButton(R.string.dialog_ok, (di, w) -> s.onSuccess(true))
//                            .setNegativeButton(R.string.dialog_cancel, (di, w) -> s.onSuccess(false))
//                            .setCancelable(true)
//                            .setOnDismissListener(di -> compositeDisposable.dispose())
//                            .create();
//
//                    AtomicBoolean ignore = new AtomicBoolean(false);
//                    compositeDisposable.add(RxTextView.textChanges(rateEdit).distinctUntilChanged().filter(text -> !ignore.get()).subscribe(text -> {
//                        try {
//                            double rate = Double.parseDouble(text);
//                            String f = "%." + Math.max(otherCurrency.getDigits(), 1) * 2 + "f";
//                            ignore.set(true);
//                            mOtherAmount = mTransaction.getAmount().multiply(BigDecimal.valueOf(rate), MathContext.DECIMAL128);
//                            amountEdit.setText(String.format(Locale.getDefault(), f, mOtherAmount.abs().doubleValue()));
//                            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(true);
//                        } catch (NumberFormatException | ArithmeticException ignored) {
//                            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(false);
//                        } finally {
//                            ignore.set(false);
//                        }
//                    }));
//                    compositeDisposable.add(RxTextView.textChanges(amountEdit).distinctUntilChanged().filter(text -> !ignore.get()).subscribe(text -> {
//                        try {
//                            double amount = Double.parseDouble(text);
//                            mOtherAmount = BigDecimal.valueOf(amount);
//                            String f = "%." + Math.max(mCurrency.getDigits(), 1) * 2 + "f";
//                            ignore.set(true);
//                            rateEdit.setText(String.format(Locale.getDefault(), f, amount / mTransaction.getAmount().abs().doubleValue()));
//                            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(true);
//                        } catch (NumberFormatException | ArithmeticException ignored) {
//                            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(false);
//                        } finally {
//                            ignore.set(false);
//                        }
//                    }));
//
//                    dialog.show();
                } else {
                    s.onSuccess(true);
                }
            } else {
                s.onSuccess(true);
            }
        });
    }

    private void saveTransaction() {
        //updating balance
        Account account = mDatabase.getAccountDao().get(mTransaction.getAccountId());
        if (account != null) {
            account.setBalance(BigDecimal.valueOf(mDatabase.getAccountDao().getBalance(account.getId())));
            mDatabase.getAccountDao().update(account);
        } else {
            return;
        }
        Account otherAccount = mOtherAccountId != null
                ? mDatabase.getAccountDao().get(mOtherAccountId)
                : null;
        if (otherAccount != null) {
            otherAccount.setBalance(BigDecimal.valueOf(mDatabase.getAccountDao().getBalance(otherAccount.getId())));
            mDatabase.getAccountDao().update(otherAccount);
        }
        if (mTransaction.getId() > 0) {
            Transaction oldTransaction = mDatabase.getTransactionDao().get(mTransactionId);
            if (oldTransaction.getAccountId() != mTransaction.getAccountId()) {
                //Changed transaction account
                Account oldAccount = mDatabase.getAccountDao().get(oldTransaction.getAccountId());
                if (oldAccount.getBalance() == null) {
                    oldAccount.setBalance(BigDecimal.valueOf(mDatabase.getAccountDao().getBalance(oldAccount.getId())));
                }
                oldAccount.setBalance(oldAccount.getBalance().subtract(oldTransaction.getAmount()));
                mDatabase.getAccountDao().update(oldAccount);
            } else {
                //The same account
                account.setBalance(account.getBalance().subtract(oldTransaction.getAmount()));
            }
            if (oldTransaction.getOtherTransactionId() != null) {
                //Edited transfer - need to update other account balance
                Transaction oldOtherTransaction = mDatabase.getTransactionDao().get(oldTransaction.getOtherTransactionId());
                Account oldOtherAccount = mDatabase.getAccountDao().get(oldOtherTransaction.getAccountId());
                if (oldOtherAccount != null) {
                    BigDecimal oldOtherBalance = BigDecimal.valueOf(mDatabase.getAccountDao().getBalance(oldOtherAccount.getId()));
                    oldOtherAccount.setBalance(oldOtherBalance.subtract(oldOtherTransaction.getAmount()));
                    mDatabase.getAccountDao().update(oldOtherAccount);
                }
                if (mTransaction.getOtherTransactionId() == null) {
                    //removing transaction when changing transfer to transaction
                    oldOtherTransaction.setOtherTransactionId(null); //preventing removal of initial transaction
                    mDatabase.getTransactionDao().removeTransaction(oldOtherTransaction);
                }
            }
        }
        account.setBalance(account.getBalance().add(mTransaction.getAmount()));
        mDatabase.getAccountDao().update(account);

        Transaction otherTransaction = null;
        if (otherAccount != null) {
            otherTransaction = mTransaction.getId() > 0 && mTransaction.getOtherTransactionId() != null ?
                    mDatabase.getTransactionDao().get(mTransaction.getOtherTransactionId()) :
                    new Transaction();
            otherTransaction.setReceiverId(null);
            otherTransaction.setDate(mTransaction.getDate());
            otherTransaction.setAccountId(mOtherAccountId);
            if (otherAccount.getCurrencyId() != mCurrency.getId()) {
                mOtherAmount = mOtherAmount.abs().multiply(BigDecimal.valueOf(mTransaction.getAmount().negate().signum()));
                otherTransaction.setAmount(mOtherAmount);
            } else {
                otherTransaction.setAmount(mTransaction.getAmount().negate());
            }
            otherTransaction.setCategoryId(null);
            otherTransaction.setProjectId(mTransaction.getProjectId());
            otherTransaction.setConfirmed(mTransaction.isConfirmed());
            otherTransaction.setMemo(mTransaction.getMemo());
            otherTransaction.setContact(mTransaction.getContact());

            otherAccount.setBalance(otherAccount.getBalance().add(otherTransaction.getAmount()));
            mDatabase.getAccountDao().update(otherAccount);
        }
        //Saving transaction
        if (mTransaction.getId() > 0) {
            mDatabase.getTransactionDao().update(mTransaction);
        } else {
            mTransactionId = (int) mDatabase.getTransactionDao().add(mTransaction);
            mTransaction.setId(mTransactionId);
            mDatabase.getTransactionDao().update(mTransaction);
        }
        //Saving other transaction
        if (otherTransaction != null) {
            if (otherTransaction.getId() > 0) {
                mDatabase.getTransactionDao().update(otherTransaction);
            } else {
                //Created new other transaction, making link
                otherTransaction.setOtherTransactionId(mTransactionId);
                int otherTransactionId = (int) mDatabase.getTransactionDao().add(otherTransaction);

                mTransaction.setOtherTransactionId(otherTransactionId);
                mDatabase.getTransactionDao().update(mTransaction);
            }
        }

        WidgetHelper.updateWidgets(getActivity());
    }

    private void saveScheduledTransaction() {
        ScheduledTransaction scheduledTransaction = mTransactionId > 0 ?
                mDatabase.getScheduledTransactionDao().get(mTransactionId) :
                new ScheduledTransaction();
        scheduledTransaction.setReceiverId(mTransaction.getReceiverId());
        scheduledTransaction.setDate(mTransaction.getDate());
        scheduledTransaction.setAccountId(mTransaction.getAccountId());
        scheduledTransaction.setAmount(mTransaction.getAmount());
        scheduledTransaction.setCategoryId(mTransaction.getCategoryId());
        scheduledTransaction.setProjectId(mTransaction.getProjectId());
        scheduledTransaction.setConfirmed(mTransaction.isConfirmed());
        scheduledTransaction.setNumber(mTransaction.getNumber());
        scheduledTransaction.setMemo(mTransaction.getMemo());
        scheduledTransaction.setContact(mTransaction.getContact());
        if (mOtherAccountId == null) {
            scheduledTransaction.setOtherTransactionId(null);
        }

        if (scheduledTransaction.getId() > 0) {
            ScheduledTransaction oldTransaction = mDatabase.getScheduledTransactionDao().get(mTransactionId);
            if (oldTransaction.getOtherTransactionId() != null) {
                //Edited transfer - need to update other account balance
                ScheduledTransaction oldOtherTransaction = mDatabase.getScheduledTransactionDao().get(oldTransaction.getOtherTransactionId());
                if (scheduledTransaction.getOtherTransactionId() == null) {
                    //removing transaction when changing transfer to transaction
                    oldOtherTransaction.setOtherTransactionId(null); //preventing removal of initial transaction
                    mDatabase.getScheduledTransactionDao().remove(oldOtherTransaction);
                }
            }
        }


        ScheduledTransaction otherScheduledTransaction = null;
        if (mOtherAccountId != null) {
            otherScheduledTransaction = mTransaction.getOtherTransactionId() != null
                    ? mDatabase.getScheduledTransactionDao().get(mTransaction.getOtherTransactionId())
                    : new ScheduledTransaction();
            otherScheduledTransaction.setType(ScheduleType.None);
            otherScheduledTransaction.setReceiverId(null);
            otherScheduledTransaction.setDate(mTransaction.getDate());
            otherScheduledTransaction.setAccountId(mOtherAccountId);
            Account otherAccount = mDatabase.getAccountDao().get(mOtherAccountId);
            if (otherAccount != null) {
                if (otherAccount.getCurrencyId() != mCurrency.getId()) {
                    mOtherAmount = mOtherAmount.abs().multiply(BigDecimal.valueOf(mTransaction.getAmount().negate().signum()));
                    otherScheduledTransaction.setAmount(mOtherAmount);
                } else {
                    otherScheduledTransaction.setAmount(mTransaction.getAmount().negate());
                }
            }
            otherScheduledTransaction.setCategoryId(null);
            otherScheduledTransaction.setProjectId(mTransaction.getProjectId());
            otherScheduledTransaction.setConfirmed(mTransaction.isConfirmed());
            otherScheduledTransaction.setMemo(mTransaction.getMemo());
            otherScheduledTransaction.setContact(mTransaction.getContact());
        }
        //Saving transaction
        if (mTransactionId > 0) {
            mDatabase.getScheduledTransactionDao().update(scheduledTransaction);
        } else {
            mTransactionId = (int) mDatabase.getScheduledTransactionDao().add(scheduledTransaction);
            scheduledTransaction.setId(mTransactionId);
            mTransaction.setId(mTransactionId);
        }
        //Saving other transaction
        if (otherScheduledTransaction != null) {
            if (otherScheduledTransaction.getId() > 0) {
                mDatabase.getScheduledTransactionDao().update(otherScheduledTransaction);
            } else {
                //Created new other transaction, making link
                otherScheduledTransaction.setOtherTransactionId(mTransactionId);
                int otherTransactionId = (int) mDatabase.getScheduledTransactionDao().add(otherScheduledTransaction);

                mTransaction.setOtherTransactionId(otherTransactionId);
                scheduledTransaction.setOtherTransactionId(otherTransactionId);
                mDatabase.getScheduledTransactionDao().update(scheduledTransaction);
            }
        }
    }
}
