package ru.alexeystarchikov.moneywallet;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ContentResolver;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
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
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatAutoCompleteTextView;
import androidx.core.app.ActivityCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.OnClick;
import butterknife.OnTouch;
import butterknife.Unbinder;
import io.reactivex.Single;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dialogs.AccountSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.CategorySelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.CurrencyTransferDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ProjectSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ReceiverSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel;
import ru.alexeystarchikov.moneywallet.helpers.ReceiptInfo;

import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class TransactionTransactionFragment extends TransactionFragmentBase
        implements TransactionUseLocation, TransactionPrepare, TransactionScan {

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

    private static final int CONTACTS_PERMISSION_REQUEST = 1;
    private Unbinder mUnbinder;

    @Inject
    ViewModelProvider.Factory mViewModelFactory;

    private TransactionEditViewModel mViewModel;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            mViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory).get(TransactionEditViewModel.class);
        }
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mViewModel.date().observe(getViewLifecycleOwner(), this::updateDateTime);
        mViewModel.accountText().observe(getViewLifecycleOwner(), mAccountButton::setText);
        mViewModel.amountText().observe(getViewLifecycleOwner(), mAmountButton::setText);
        mViewModel.accountBalanceText().observe(getViewLifecycleOwner(), mAccountBalanceTextView::setText);
        mViewModel.categoryText().observe(getViewLifecycleOwner(), mCategoryButton::setText);
        mViewModel.receiverText().observe(getViewLifecycleOwner(), mReceiverButton::setText);
        mViewModel.projectText().observe(getViewLifecycleOwner(), mProjectButton::setText);
        mViewModel.useLocation().observe(getViewLifecycleOwner(), mUseLocationSwitch::setChecked);
        mViewModel.locationAvailable().observe(getViewLifecycleOwner(), x -> mUseLocationSwitch.setVisibility(x ? View.VISIBLE : View.GONE));
        mViewModel.memo().observe(getViewLifecycleOwner(), mMemoEditText::setText);
        mViewModel.number().observe(getViewLifecycleOwner(), mNumberEditText::setText);
        mViewModel.confirmed().observe(getViewLifecycleOwner(), mConfirmedCheckBox::setChecked);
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

        ArrayAdapter<String> contactAdapter = new ArrayAdapter<>(
                getContext(),
                android.R.layout.simple_dropdown_item_1line,
                getContactList()
        );
        if (mContactTextView != null) {
            mContactTextView.setAdapter(contactAdapter);
        }
    }

    @BindView(R.id.transaction_edit_date)
    TextView mDateTextView;
    @BindView(R.id.transaction_edit_time)
    TextView mTimeTextView;
    @BindView(R.id.transaction_edit_use_location)
    Switch mUseLocationSwitch;
    @BindView(R.id.transaction_edit_memo)
    TextInputEditText mMemoEditText;
    @BindView(R.id.transaction_edit_number)
    TextInputEditText mNumberEditText;
    @BindView(R.id.transaction_edit_amount)
    Button mAmountButton;
    @BindView(R.id.transaction_edit_account_header_balance)
    TextView mAccountBalanceTextView;
    @BindView(R.id.transaction_edit_project)
    Button mProjectButton;
    @BindView(R.id.transaction_edit_category)
    Button mCategoryButton;
    @BindView(R.id.transaction_edit_receiver)
    Button mReceiverButton;
    @BindView(R.id.transaction_edit_account)
    Button mAccountButton;
    @BindView(R.id.transaction_edit_contact)
    AppCompatAutoCompleteTextView mContactTextView;
    @BindView(R.id.transaction_edit_confirmation)
    CheckBox mConfirmedCheckBox;
    private CompositeDisposable mDisposable = new CompositeDisposable();

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_transaction_transaction, container, false);

        mUnbinder = ButterKnife.bind(this, view);

//        DisplayMetrics metrics = getContext().getResources().getDisplayMetrics();
//        lp.setMargins(0, 0, 0,
//                (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 80, getResources().getDisplayMetrics()));

        if (getContext() != null && getActivity() != null && getFragmentManager() != null) {
            mDisposable.add(RxTextView.textChanges(mMemoEditText).distinctUntilChanged().subscribe(mViewModel::setMemo));

            mDisposable.add(RxTextView.textChanges(mNumberEditText).distinctUntilChanged().subscribe(mViewModel::setNumber));

            mDisposable.add(
                    RxTextView.textChanges(mContactTextView)
                            .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                            .distinctUntilChanged()
                            .observeOn(AndroidSchedulers.mainThread())
                            .subscribe(text -> {
                                if (mContactTextView.getAdapter() == null) {
                                    SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getActivity());
                                    boolean hasContactsPermission = ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.READ_CONTACTS)
                                            == PackageManager.PERMISSION_GRANTED;
                                    if (hasContactsPermission) {
                                        createContactsAdapter();
                                    } else if (!preferences.getBoolean("asked_for_contact_permissions", false)) {
                                        preferences.edit().putBoolean("asked_for_contact_permissions", true).apply();
                                        requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, CONTACTS_PERMISSION_REQUEST);
                                    }
                                }
                                mViewModel.setContact(text);
                            }));
        }

        return view;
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
        super.onDestroy();
        mDisposable.dispose();
    }

    @OnClick(R.id.transaction_edit_date)
    void dateClick() {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(mViewModel.getDate());
        if (getContext() != null) {
            DatePickerDialog datePickerDialog = new DatePickerDialog(getContext(),
                    (datePicker, year, month, dayOfMonth) -> {
                        Calendar calendar2 = Calendar.getInstance();
                        calendar2.setTime(mViewModel.getDate());
                        calendar2.set(Calendar.YEAR, year);
                        calendar2.set(Calendar.MONTH, month);
                        calendar2.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                        mViewModel.setDate(calendar2.getTime());
                    },
                    calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)
            );
            datePickerDialog.show();
        }
    }

    @OnClick(R.id.transaction_edit_time)
    void timeClick() {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(mViewModel.getDate());
        TimePickerDialog timePickerDialog = new TimePickerDialog(getContext(),
                (timePicker, hourOfDay, minute) -> {
                    Calendar calendar2 = Calendar.getInstance();
                    calendar2.setTime(mViewModel.getDate());
                    calendar2.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    calendar2.set(Calendar.MINUTE, minute);
                    mViewModel.setDate(calendar2.getTime());
                },
                calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE),
                android.text.format.DateFormat.is24HourFormat(getContext())
        );
        timePickerDialog.show();
    }

    @OnTouch({R.id.transaction_edit_date, R.id.transaction_edit_time})
    boolean dateTimeTouch(TextView v, MotionEvent event) {
        final int DRAWABLE_LEFT = 0;
//                final int DRAWABLE_TOP = 1;
//                final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;

        final Drawable[] drawables = v.getCompoundDrawables();
        if (drawables.length > 0 && event.getAction() == MotionEvent.ACTION_UP) {
            if (event.getX() <= drawables[DRAWABLE_LEFT].getBounds().width()) {
                v.callOnClick();
                return true;
            } else {
                return v.performClick();
            }
        }
        return false;
    }

    @OnClick(R.id.transaction_edit_amount)
    void amountClick() {
        if (getActivity() == null)
            return;

        Category category = mViewModel.getCategory();
        boolean negative;
        BigDecimal amount = mViewModel.getAmount();
        if (amount.compareTo(BigDecimal.ZERO) == 0) {
            negative = category == null || !category.isIncome();
        } else {
            negative = amount.compareTo(BigDecimal.ZERO) < 0;
        }
        AmountDialogFragment dialog = AmountDialogFragment.newInstance(amount, mViewModel.getCurrency(), negative);
        dialog.setAmountDialogListener(mViewModel::setAmount);
        dialog.show(getActivity().getSupportFragmentManager(), "AmountEditDialog");
    }

    @OnClick(R.id.transaction_edit_receiver)
    void receiverClick() {
        if (getActivity() == null)
            return;

        ReceiverSelectionDialogFragment fragment =
                ReceiverSelectionDialogFragment.newInstance(mViewModel.getReceiver());
        fragment.setOnReceiverSelectionDialogListener(mViewModel::setReceiver);
        fragment.show(getActivity().getSupportFragmentManager(), "Receiver");
    }

    @OnClick(R.id.transaction_edit_receiver_clear)
    void clearReceiverClick() {
        mViewModel.clearReceiver();
    }

    @OnClick(R.id.transaction_edit_account)
    void accountClick() {
        mDisposable.add(AccountSelectionDialogFragment.select(getFragmentManager(), mViewModel.getAccount().getId())
                .subscribe(mViewModel::setAccount));
    }

    @OnClick(R.id.transaction_edit_category)
    void categoryClick() {
        if (mViewModel.hasSplits()) {
            if (getContext() != null) {
                new AlertDialog.Builder(getContext())
                        .setMessage(R.string.splits_reset_ask)
                        .setPositiveButton(R.string.dialog_yes, (d, w) -> selectCategory())
                        .setNegativeButton(R.string.dialog_no, null)
                        .show();
            }
        } else {
            selectCategory();
        }
    }

    @OnClick(R.id.transaction_edit_category_clear)
    void clearCategoryClick() {
        if (mViewModel.hasSplits()) {
            if (getContext() != null) {
                new AlertDialog.Builder(getContext())
                        .setMessage(R.string.splits_reset_ask)
                        .setPositiveButton(R.string.dialog_yes, (d, w) -> mViewModel.clearCategory())
                        .setNegativeButton(R.string.dialog_no, null)
                        .show();
            }
        } else {
            mViewModel.clearCategory();
        }
    }

    @OnCheckedChanged(R.id.transaction_edit_use_location)
    void locationChange(boolean flag) {
        mViewModel.setUseLocation(flag);
    }

    @OnClick(R.id.transaction_edit_project)
    void projectClick() {
        if (mViewModel.hasSplits()) {
            if (getContext() != null) {
                new AlertDialog.Builder(getContext())
                        .setMessage(R.string.splits_reset_ask)
                        .setPositiveButton(R.string.dialog_yes, (d, w) -> selectProject())
                        .setNegativeButton(R.string.dialog_no, null)
                        .show();
            }
        } else {
            selectProject();
        }
    }

    @OnClick(R.id.transaction_edit_project_clear)
    void clearProjectClick() {
        if (mViewModel.hasSplits()) {
            if (getContext() != null) {
                new AlertDialog.Builder(getContext())
                        .setMessage(R.string.splits_reset_ask)
                        .setPositiveButton(R.string.dialog_yes, (d, w) -> mViewModel.clearProject())
                        .setNegativeButton(R.string.dialog_no, null)
                        .show();
            }
        } else {
            mViewModel.clearProject();
        }
    }

    @OnTouch(R.id.transaction_edit_number)
    boolean generateNumberTouch(TextView v, MotionEvent event) {
        //final int DRAWABLE_LEFT = 0;
        //final int DRAWABLE_TOP = 1;
        final int DRAWABLE_RIGHT = 2;
        //final int DRAWABLE_BOTTOM = 3;

        if (event.getAction() == MotionEvent.ACTION_UP) {
            if (event.getRawX() >= (v.getRight() - v.getCompoundDrawables()[DRAWABLE_RIGHT].getBounds().width())) {
                // your action here
                mViewModel.generateNumber();

                return true;
            }
        }
        return v.performClick();
    }

    @OnCheckedChanged(R.id.transaction_edit_confirmation)
    void confirmationChange(boolean state) {
        mViewModel.setConfirmed(state);
    }

    private void selectCategory() {
        if (getActivity() != null) {
            CategorySelectionDialogFragment fragment =
                    CategorySelectionDialogFragment.newInstance(
                            mViewModel.getCategory(),
                            mViewModel.getOtherAccount(),
                            true
                    );
            fragment.setOnCategorySelectionDialogListener(new CategorySelectionDialogFragment.CategorySelectionDialogListener() {
                @Override
                public void onCategorySelected(Category category) {
                    mViewModel.setCategory(category);
                }

                @Override
                public void onAccountSelected(Account account) {
                    mViewModel.setOtherAccount(account);
                }
            });
            fragment.show(getActivity().getSupportFragmentManager(), "Category");
        }
    }

    private void selectProject() {
        if (getActivity() != null) {
            ProjectSelectionDialogFragment fragment =
                    ProjectSelectionDialogFragment.newInstance(mViewModel.getProject());
            fragment.setOnProjectSelectionDialogListener(project -> mViewModel.setProject(project));
            fragment.show(getActivity().getSupportFragmentManager(), "Project");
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
                    String name = cur.getString(cur.getColumnIndex(
                            ContactsContract.Contacts.DISPLAY_NAME));

                    if (name != null) {
                        contacts.add(name);
                    }
                }
            }
            if (cur != null) {
                cur.close();
            }
        }
        return contacts;
    }

    private void updateDateTime(Date date) {
        if (mDateTextView != null) {
            DateFormat dateFormat = android.text.format.DateFormat.getDateFormat(getActivity());
            mDateTextView.setText(dateFormat.format(date));
        }
        if (mTimeTextView != null) {
            DateFormat timeFormat = android.text.format.DateFormat.getTimeFormat(getActivity());
            mTimeTextView.setText(timeFormat.format(date));
        }
    }

    @Override
    public boolean canSave() {
        return true;
    }

    @Override
    public int saveTransaction(int transactionId) {
        return 0;
    }

    @Override
    public boolean useLocation() {
        return true;
    }

    @Override
    public Single<Boolean> prepare() {
//        if (getContext() == null || mTransaction == null || mTransaction.getAmount() == null)
        if (getContext() == null)
            return Single.never();

        return Single.create(s -> {
            //Checking for currency transfer
            if (mViewModel.getOtherAccount() != null) {
                Currency otherCurrency = mDatabase.getCurrencyDao().get(mViewModel.getOtherAccount().getCurrencyId());
                if (mViewModel.getCurrency().getId() != otherCurrency.getId()) {
                    mDisposable.add(
                            CurrencyTransferDialogFragment.transfer(getFragmentManager(), mViewModel.getAmount(), mViewModel.getCurrency().getId(), otherCurrency.getId())
                                    .subscribe(
                                            x -> {
                                                mViewModel.setOtherAmount(x);
                                                s.onSuccess(true);
                                            },
                                            error -> s.onSuccess(false)));
                } else {
                    s.onSuccess(true);
                }
            } else {
                s.onSuccess(true);
            }
        });
    }

    @Override
    public void scan(ReceiptInfo receiptInfo) {
        int sign = receiptInfo.type == 1 ? -1 : 1;
        BigDecimal amount = BigDecimal.valueOf(receiptInfo.amount * sign);
        mViewModel.setDate(receiptInfo.date);
        mViewModel.setAmount(amount);
    }
}
