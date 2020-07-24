package ru.alexeystarchikov.moneywallet;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputEditText;
import com.hootsuite.nachos.NachoTextView;
import com.hootsuite.nachos.terminator.ChipTerminatorHandler;

import java.math.BigDecimal;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.ActivityResultRegistry;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatAutoCompleteTextView;
import androidx.core.app.ActivityCompat;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LiveData;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.OnClick;
import butterknife.OnTouch;
import butterknife.Unbinder;
import io.reactivex.android.schedulers.AndroidSchedulers;
import ru.alexeystarchikov.moneywallet.Dialogs.AccountSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.CategorySelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ProjectSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ReceiverSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.TransactionFieldsReorderDialogFragment;
import ru.alexeystarchikov.moneywallet.models.Account;
import ru.alexeystarchikov.moneywallet.models.Category;
import ru.alexeystarchikov.moneywallet.models.Receiver;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class TransactionTransactionFragment extends TransactionFragmentBase {

    public static TransactionTransactionFragment newInstance() {
        return new TransactionTransactionFragment();
    }

    private Unbinder mUnbinder;
    private LifecycleObserver observer;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getActivity() != null) {
            observer = new LifecycleObserver(
                    getActivity().getActivityResultRegistry(),
                    allow -> {
                        if (allow)
                            createContactsAdapter();
                    }
            );
            getLifecycle().addObserver(observer);
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel.date().observe(getViewLifecycleOwner(), this::updateDateTime);
        viewModel.accountText().observe(getViewLifecycleOwner(), mAccountButton::setText);
        viewModel.amountText().observe(getViewLifecycleOwner(), mAmountButton::setText);
        viewModel.accountBalanceText().observe(getViewLifecycleOwner(), mAccountBalanceTextView::setText);
        viewModel.categoryText().observe(getViewLifecycleOwner(), mCategoryButton::setText);
        viewModel.receiverText().observe(getViewLifecycleOwner(), mReceiverButton::setText);
        viewModel.projectText().observe(getViewLifecycleOwner(), mProjectButton::setText);
        if (getContext() != null) {
            if (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                viewModel.transactionLocation().observe(getViewLifecycleOwner(), mUseLocationSwitch::setChecked);
                viewModel.editMode().observe(getViewLifecycleOwner(), x -> mUseLocationSwitch.setVisibility(x || viewModel.isScheduledMode() ? View.GONE : View.VISIBLE));
            } else {
                mUseLocationSwitch.setVisibility(View.GONE);
            }
        }

        viewModel.memo().observe(getViewLifecycleOwner(), text -> {
            String oldText = mMemoEditText.getText() != null ? mMemoEditText.getText().toString() : null;
            if (StringUtils.textChanged(text, oldText)) {
                mMemoEditText.setText(text);
            }
        });
        viewModel.number().observe(getViewLifecycleOwner(), text -> {
            String oldText = mNumberEditText.getText() != null ? mNumberEditText.getText().toString() : null;
            if (StringUtils.textChanged(text, oldText)) {
                mNumberEditText.setText(text);
            }
        });
        viewModel.confirmed().observe(getViewLifecycleOwner(), mConfirmedCheckBox::setChecked);
        viewModel.contact().observe(getViewLifecycleOwner(), text -> {
            String oldText = mContactTextView.getText() != null ? mContactTextView.getText().toString() : null;
            if (StringUtils.textChanged(text, oldText)) {
                mContactTextView.setText(text);
            }
        });
        viewModel.tags().observe(getViewLifecycleOwner(), tags -> {
            if (!Arrays.equals(tagsTextView.getChipValues().toArray(), tags.toArray())) {
                tagsTextView.setText(tags);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();

        viewModel.transactionLocation().removeObservers(getViewLifecycleOwner());
        viewModel.editMode().removeObservers(getViewLifecycleOwner());
        if (getContext() != null) {
            if (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                viewModel.transactionLocation().observe(getViewLifecycleOwner(), mUseLocationSwitch::setChecked);
                viewModel.editMode().observe(getViewLifecycleOwner(), x -> mUseLocationSwitch.setVisibility(x || viewModel.isScheduledMode() ? View.GONE : View.VISIBLE));
            } else {
                mUseLocationSwitch.setVisibility(View.GONE);
            }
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

    @BindView(R.id.items_layout)
    LinearLayout itemsLayout;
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
    @BindView(R.id.tags_text_view)
    NachoTextView tagsTextView;
    @BindView(R.id.layout_tags)
    View tagsLayout;

    private ArrayAdapter<String> tagsAdapter;

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_transaction_transaction, container, false);

        mUnbinder = ButterKnife.bind(this, view);

        tagsLayout.setVisibility(viewModel.isScheduledMode() ? View.GONE : View.VISIBLE);
        tagsTextView.addChipTerminator(',', ChipTerminatorHandler.BEHAVIOR_CHIPIFY_TO_TERMINATOR);
        tagsTextView.addChipTerminator(';', ChipTerminatorHandler.BEHAVIOR_CHIPIFY_TO_TERMINATOR);
        tagsTextView.addChipTerminator('\n', ChipTerminatorHandler.BEHAVIOR_CHIPIFY_TO_TERMINATOR);
        tagsTextView.enableEditChipOnTouch(false, true);
        RxTextView.textChanges(tagsTextView)
                .debounce(Settings.SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .observeOn(AndroidSchedulers.mainThread())
                .filter(x -> tagsTextView != null)
                .doOnNext(text -> {
                    if (tagsTextView == null)
                        return;

                    for (String tag : tagsTextView.getChipValues()) {
                        if (tagsAdapter.getPosition(tag) < 0)
                            tagsAdapter.add(tag);
                    }
                    viewModel.setTags(tagsTextView.getChipValues());
                })
                .subscribe();
        if (getContext() != null) {
            tagsAdapter = new ArrayAdapter<>(
                    getContext(),
                    android.R.layout.simple_dropdown_item_1line,
                    database.getTagDao().getAllTags()
            );
            tagsTextView.setAdapter(tagsAdapter);
//            tagsTextView.setChipTokenizer(new SpanChipTokenizer<ChipSpan>(
//                    getContext(),
//                    new ChipSpanChipCreator() {
//                        @Override
//                        public ChipSpan createChip(@NonNull Context context, @NonNull CharSequence text, Object data) {
//                            if (!updatingTags) {
//                                String tag = text.toString();
//                                if (tagsAdapter.getPosition(tag) >= 0)
//                                    tagsAdapter.remove(tag);
//                                mViewModel.addTag(tag);
//                            }
//                            return super.createChip(context, text, data);
//                        }
//                    },
//                    ChipSpan.class) {
//                @Override
//                public void deleteChip(Chip chip, Editable text) {
//                    if (!updatingTags) {
//                        String tag = chip.getText().toString();
//                        if (tagsAdapter.getPosition(tag) < 0)
//                            tagsAdapter.add(tag);
//                        mViewModel.removeTag(tag);
//                    }
//                    super.deleteChip(chip, text);
//                }
//            });
        }

        if (getContext() != null && getActivity() != null) {
            RxTextView.textChanges(mMemoEditText).distinctUntilChanged().doOnNext(viewModel::setMemo).subscribe();
            RxTextView.textChanges(mNumberEditText).distinctUntilChanged().doOnNext(viewModel::setNumber).subscribe();
            RxTextView.textChanges(mContactTextView)
                    .debounce(Settings.SEARCH_DELAY, TimeUnit.MILLISECONDS)
                    .distinctUntilChanged()
                    .observeOn(AndroidSchedulers.mainThread())
                    .doOnNext(text -> {
                        if (mContactTextView != null && mContactTextView.getAdapter() == null) {
                            boolean hasContactsPermission = ActivityCompat.checkSelfPermission(getActivity(), Manifest.permission.READ_CONTACTS)
                                    == PackageManager.PERMISSION_GRANTED;
                            if (!hasContactsPermission) {
                                if (ActivityCompat.shouldShowRequestPermissionRationale(getActivity(), Manifest.permission.READ_CONTACTS)) {
                                    new AlertDialog.Builder(getActivity())
                                            .setTitle(R.string.dialog_permissions_contacts_request_title)
                                            .setMessage(R.string.dialog_permissions_contacts_request_message)
                                            .setPositiveButton(R.string.dialog_permissions_request, (di, w) -> observer.requestContactPermission())
                                            .setNegativeButton(R.string.dialog_permissions_deny, null)
                                            .show();
                                } else {
                                    observer.requestContactPermission();
                                }
                                return;
                            }
                            createContactsAdapter();
                        }
                        viewModel.setContact(text);
                    })
                    .subscribe();
        }

        reorderFields();

        return view;
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_transaction_transaction, menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.menu_reorder_fields && getActivity() != null) {
            TransactionFieldsReorderDialogFragment reorderDialogFragment = new TransactionFieldsReorderDialogFragment();
            reorderDialogFragment.setOnApplyListener((di, w) -> reorderFields());
            reorderDialogFragment.show(getActivity().getSupportFragmentManager(), "ReorderFields");
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onDestroyView() {
        if (mUnbinder != null) {
            mUnbinder.unbind();
        }
        super.onDestroyView();
    }

    @OnClick(R.id.transaction_edit_date)
    void dateClick() {
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.setTime(viewModel.getDate());
        if (getContext() != null) {
            DatePickerDialog datePickerDialog = new DatePickerDialog(getContext(),
                    (datePicker, year, month, dayOfMonth) -> {
                        Calendar calendar2 = Calendar.getInstance(Locale.getDefault());
                        calendar2.setTime(viewModel.getDate());
                        calendar2.set(Calendar.YEAR, year);
                        calendar2.set(Calendar.MONTH, month);
                        calendar2.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                        viewModel.setDate(calendar2.getTime());
                    },
                    calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)
            );
            datePickerDialog.show();
        }
    }

    @OnClick(R.id.transaction_edit_time)
    void timeClick() {
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.setTime(viewModel.getDate());
        TimePickerDialog timePickerDialog = new TimePickerDialog(getContext(),
                (timePicker, hourOfDay, minute) -> {
                    Calendar calendar2 = Calendar.getInstance(Locale.getDefault());
                    calendar2.setTime(viewModel.getDate());
                    calendar2.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    calendar2.set(Calendar.MINUTE, minute);
                    viewModel.setDate(calendar2.getTime());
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

        Category category = viewModel.getCategory();
        boolean negative;
        BigDecimal amount = viewModel.getAmount();
        if (amount.compareTo(BigDecimal.ZERO) == 0) {
            negative = category == null || !category.isIncome();
        } else {
            negative = amount.compareTo(BigDecimal.ZERO) < 0;
        }
        AmountDialogFragment dialog = AmountDialogFragment.newInstance(amount, viewModel.getCurrency(), negative);
        dialog.setAmountDialogListener(viewModel::setAmount);
        dialog.show(getActivity().getSupportFragmentManager(), "AmountEditDialog");
    }

    @OnClick(R.id.transaction_edit_receiver)
    void receiverClick() {
        if (getActivity() == null)
            return;

        Receiver receiver = viewModel.getReceiver();
        Location location = viewModel.getLocation();
        LiveData<Boolean> useLocationData = viewModel.transactionLocation();
        boolean useLocation = useLocationData.getValue() != null && useLocationData.getValue();
        boolean locateReceiver = !viewModel.isEditMode() && useLocation;
        ReceiverSelectionDialogFragment fragment =
                ReceiverSelectionDialogFragment.newInstance(
                        receiver,
                        locateReceiver,
                        locateReceiver && location != null ? location.getLatitude() : null,
                        locateReceiver && location != null ? location.getLongitude() : null
                );
        fragment.setOnReceiverSelectionDialogListener(viewModel::setReceiver);
        fragment.show(getActivity().getSupportFragmentManager(), "Receiver");
    }

    @OnClick(R.id.transaction_edit_receiver_clear)
    void clearReceiverClick() {
        viewModel.clearReceiver();
    }

    @OnClick(R.id.transaction_edit_account)
    void accountClick() {
        AccountSelectionDialogFragment.select(getParentFragmentManager(), viewModel.getAccount())
                .doOnSuccess(viewModel::setAccount)
                .subscribe();
    }

    @OnClick(R.id.transaction_edit_category)
    void categoryClick() {
        if (viewModel.hasSplits()) {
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
        if (viewModel.hasSplits()) {
            if (getContext() != null) {
                new AlertDialog.Builder(getContext())
                        .setMessage(R.string.splits_reset_ask)
                        .setPositiveButton(R.string.dialog_yes, (d, w) -> viewModel.clearCategory())
                        .setNegativeButton(R.string.dialog_no, null)
                        .show();
            }
        } else {
            viewModel.clearCategory();
        }
    }

    @OnCheckedChanged(R.id.transaction_edit_use_location)
    void locationChange(boolean flag) {
        viewModel.setTransactionLocation(flag);
    }

    @OnClick(R.id.transaction_edit_project)
    void projectClick() {
        if (viewModel.hasSplits()) {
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
        if (viewModel.hasSplits()) {
            if (getContext() != null) {
                new AlertDialog.Builder(getContext())
                        .setMessage(R.string.splits_reset_ask)
                        .setPositiveButton(R.string.dialog_yes, (d, w) -> viewModel.clearProject())
                        .setNegativeButton(R.string.dialog_no, null)
                        .show();
            }
        } else {
            viewModel.clearProject();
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
                viewModel.generateNextNumber();

                return true;
            }
        }
        return v.performClick();
    }

    @OnCheckedChanged(R.id.transaction_edit_confirmation)
    void confirmationChange(boolean state) {
        viewModel.setConfirmed(state);
    }

    private void selectCategory() {
        if (getActivity() != null) {
            CategorySelectionDialogFragment fragment =
                    CategorySelectionDialogFragment.newInstance(
                            viewModel.getCategory(),
                            viewModel.getOtherAccount(),
                            true
                    );
            fragment.setOnCategorySelectionDialogListener(new CategorySelectionDialogFragment.CategorySelectionDialogListener() {
                @Override
                public void onCategorySelected(Category category) {
                    viewModel.setCategory(category);
                }

                @Override
                public void onAccountSelected(Account account) {
                    viewModel.setOtherAccount(account);
                }
            });
            fragment.show(getActivity().getSupportFragmentManager(), "Category");
        }
    }

    private void selectProject() {
        if (getActivity() != null) {
            ProjectSelectionDialogFragment fragment =
                    ProjectSelectionDialogFragment.newInstance(viewModel.getProject());
            fragment.setOnProjectSelectionDialogListener(project -> viewModel.setProject(project));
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

    private void reorderFields() {
        if (getContext() != null) {
            List<View> views = new ArrayList<>(itemsLayout.getChildCount());
            for (int i = 0; i < itemsLayout.getChildCount(); ++i) {
                View child = itemsLayout.getChildAt(i);
                if (child.getTag() != null) {
                    views.add(child);
                }
            }
            SharedPreferences orderPrefs = getContext().getSharedPreferences(PreferencesHelper.TRANSACTION_FIELDS_ORDER_CONTAINER, Context.MODE_PRIVATE);
            for (int i = 0; i < views.size(); ++i) {
                View child = views.get(i);
                String field = child.getTag().toString();
                int position = orderPrefs.getInt(field, -1);
                if (position >= 0) {
                    itemsLayout.removeView(child);
                    itemsLayout.addView(child, position);
                }
            }
        }
    }

    static class LifecycleObserver implements DefaultLifecycleObserver {
        private ActivityResultRegistry registry;
        private ActivityResultCallback<Boolean> callback;
        private ActivityResultLauncher<String> permissionsLauncher;

        LifecycleObserver(ActivityResultRegistry registry, ActivityResultCallback<Boolean> callback) {
            this.registry = registry;
            this.callback = callback;
        }

        @Override
        public void onCreate(@NonNull LifecycleOwner owner) {
            permissionsLauncher = registry.register(this.getClass().getSimpleName() + ".ContactsPermission", owner, new ActivityResultContracts.RequestPermission(), callback);
        }

        void requestContactPermission() {
            permissionsLauncher.launch(Manifest.permission.READ_CONTACTS);
        }
    }
}
