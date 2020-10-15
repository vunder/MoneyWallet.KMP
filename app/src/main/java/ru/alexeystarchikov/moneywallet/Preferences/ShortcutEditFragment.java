package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatAutoCompleteTextView;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.hootsuite.nachos.NachoTextView;
import com.hootsuite.nachos.terminator.ChipTerminatorHandler;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dialogs.AccountSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.CategorySelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ProjectSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ReceiverSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.models.Account;
import ru.alexeystarchikov.moneywallet.models.Category;
import ru.alexeystarchikov.moneywallet.models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.Settings;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel;
import ru.alexeystarchikov.moneywallet.ViewModels.ViewModelFactory;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class ShortcutEditFragment extends Fragment {
    public static ShortcutEditFragment newInstance() {
        ShortcutEditFragment fragment = new ShortcutEditFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Inject
    MoneyWalletDatabase database;
    @Inject
    ViewModelProvider.Factory viewModelFactory;

    @BindView(R.id.items_layout)
    LinearLayout itemsLayout;
    @BindView(R.id.short_title_layout)
    TextInputLayout shortTitleLayout;
    @BindView(R.id.short_title)
    TextInputEditText shortTitleEditText;
    @BindView(R.id.long_title_layout)
    TextInputLayout longTitleLayout;
    @BindView(R.id.long_title)
    TextInputEditText longTitleEditText;
    @BindView(R.id.transaction_edit_amount)
    Button mAmountButton;
    @BindView(R.id.transaction_edit_account)
    Button mAccountButton;
    @BindView(R.id.transaction_edit_account_header_balance)
    TextView mAccountBalanceTextView;
    @BindView(R.id.transaction_edit_use_location)
    SwitchCompat locationSwitch;
    @BindView(R.id.transaction_edit_memo)
    TextInputEditText mMemoEditText;
    @BindView(R.id.transaction_edit_project)
    Button mProjectButton;
    @BindView(R.id.transaction_edit_category)
    Button mCategoryButton;
    @BindView(R.id.transaction_edit_receiver)
    Button mReceiverButton;
    @BindView(R.id.transaction_edit_confirmation)
    CheckBox mConfirmedCheckBox;
    @BindView(R.id.transaction_edit_contact)
    AppCompatAutoCompleteTextView contactTextView;
    @BindView(R.id.tags_text_view)
    NachoTextView tagsTextView;

    private TransactionEditViewModel viewModel;
    private Unbinder unbinder;
    private String id;
    private ArrayAdapter<String> tagsAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_shortcut_edit, container, false);
        unbinder = ButterKnife.bind(this, view);
        locationSwitch.setVisibility(View.GONE);

        FragmentActivity activity = getActivity();
        if (activity != null) {
            ((App) activity.getApplication()).getAppComponent().inject(this);
            if (viewModelFactory instanceof ViewModelFactory) {
                ((ViewModelFactory) viewModelFactory).clear();
            }
            viewModel = new ViewModelProvider(activity, viewModelFactory).get(TransactionEditViewModel.class);
            viewModel.init(0, false, false, false, Bundle.EMPTY);

            Bundle bundle = getActivity().getIntent().getExtras();
            if (bundle != null) {
                shortTitleEditText.setText(ShortcutsHelper.getShortTitle(bundle));
                longTitleEditText.setText(ShortcutsHelper.getLongTitle(bundle));
                Transaction transaction = ShortcutsHelper.bundleToTransaction(bundle);
                List<String> tags = ShortcutsHelper.bundleToTags(bundle);
                viewModel.initFromTransaction(transaction, tags);
                id = ShortcutsHelper.getId(bundle);
            }
            if (StringUtils.isEmpty(id)) {
                id = Long.toString(Calendar.getInstance(Locale.getDefault()).getTime().getTime());
            }
        }

        RxTextView.textChanges(mMemoEditText).distinctUntilChanged().doOnNext(viewModel::setMemo).subscribe();
        RxTextView.textChanges(contactTextView).distinctUntilChanged().doOnNext(viewModel::setContact).subscribe();
        tagsTextView.addChipTerminator(',', ChipTerminatorHandler.BEHAVIOR_CHIPIFY_TO_TERMINATOR);
        tagsTextView.addChipTerminator(';', ChipTerminatorHandler.BEHAVIOR_CHIPIFY_TO_TERMINATOR);
        tagsTextView.addChipTerminator('\n', ChipTerminatorHandler.BEHAVIOR_CHIPIFY_TO_TERMINATOR);
        tagsTextView.enableEditChipOnTouch(false, true);
        RxTextView.textChanges(tagsTextView)
                .debounce(Settings.SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .observeOn(AndroidSchedulers.mainThread())
                .doOnNext(text -> {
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

        if (savedInstanceState != null) {
            id = ShortcutsHelper.getId(savedInstanceState);
        }

        reorderFields();

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel.accountText().observe(getViewLifecycleOwner(), mAccountButton::setText);
        viewModel.amountText().observe(getViewLifecycleOwner(), mAmountButton::setText);
        viewModel.accountBalanceText().observe(getViewLifecycleOwner(), mAccountBalanceTextView::setText);
        viewModel.categoryText().observe(getViewLifecycleOwner(), mCategoryButton::setText);
        viewModel.receiverText().observe(getViewLifecycleOwner(), mReceiverButton::setText);
        viewModel.projectText().observe(getViewLifecycleOwner(), mProjectButton::setText);
        viewModel.memo().observe(getViewLifecycleOwner(), text -> {
            String oldText = mMemoEditText.getText() != null ? mMemoEditText.getText().toString() : null;
            if (StringUtils.textChanged(text, oldText)) {
                mMemoEditText.setText(text);
            }
        });
        viewModel.confirmed().observe(getViewLifecycleOwner(), mConfirmedCheckBox::setChecked);
        viewModel.contact().observe(getViewLifecycleOwner(), text -> {
            String oldText = contactTextView.getText() != null ? contactTextView.getText().toString() : null;
            if (StringUtils.textChanged(text, oldText)) {
                contactTextView.setText(text);
            }
        });
        viewModel.tags().observe(getViewLifecycleOwner(), tags -> {
            if (!Arrays.equals(tagsTextView.getChipValues().toArray(), tags.toArray())) {
                tagsTextView.setText(tags);
            }
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        ShortcutsHelper.setId(outState, id);
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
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
        AmountDialogFragment dialog = AmountDialogFragment.Companion.newInstance(amount, viewModel.getCurrency(), negative);
        dialog.setAmountDialogListener(viewModel::setAmount);
        dialog.show(getActivity().getSupportFragmentManager(), "AmountEditDialog");
    }

    @OnClick(R.id.transaction_edit_receiver)
    void receiverClick() {
        if (getActivity() == null)
            return;

        ReceiverSelectionDialogFragment fragment =
                ReceiverSelectionDialogFragment.newInstance(viewModel.getReceiver(), true);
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

    @OnCheckedChanged(R.id.transaction_edit_confirmation)
    void confirmationChange(boolean state) {
        viewModel.setConfirmed(state);
    }

    @RequiresApi(api = Build.VERSION_CODES.N_MR1)
    @OnClick(R.id.save_shortcut)
    void saveShortcutClick() {
        if (StringUtils.isEmpty(shortTitleEditText.getText())) {
            shortTitleLayout.setError(getString(R.string.prefs_shortcuts_edit_short_title_error));
            return;
        }
        shortTitleLayout.setError(null);

        if (StringUtils.isEmpty(longTitleEditText.getText())) {
            longTitleLayout.setError(getString(R.string.prefs_shortcuts_edit_long_title_error));
            return;
        }
        longTitleLayout.setError(null);

        Transaction transaction = viewModel.asTransaction();
        ShortcutInfo info = ShortcutsHelper.transactionToShortcut(
                getContext(),
                id,
                shortTitleEditText.getText() != null ? shortTitleEditText.getText().toString() : null,
                longTitleEditText.getText() != null ? longTitleEditText.getText().toString() : null,
                transaction,
                viewModel.getTags()
        );
        if (getActivity() == null)
            return;
        ShortcutManager shortcutManager = getActivity().getSystemService(ShortcutManager.class);
        if (shortcutManager == null)
            return;
        List<ShortcutInfo> shortcuts = shortcutManager.getDynamicShortcuts();
        //Finding existing index
        int index = -1;
        for (int i = 0; i < shortcuts.size(); ++i) {
            if (shortcuts.get(i).getId().equals(id)) {
                index = i;
                break;
            }
        }
        if (index >= 0) {
            shortcuts.set(index, info);
        } else {
            shortcuts.add(info);
        }
        shortcutManager.removeAllDynamicShortcuts();
        shortcutManager.setDynamicShortcuts(shortcuts);
        getActivity().onBackPressed();
    }

    private void selectCategory() {
        if (getActivity() != null) {
            CategorySelectionDialogFragment fragment =
                    CategorySelectionDialogFragment.Companion.newInstance(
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

    private void reorderFields() {
        if (getContext() != null) {
            List<View> views = new ArrayList<>(itemsLayout.getChildCount());
            // Shifting because of "short" and "long" title fields
            for (int i = 3; i < itemsLayout.getChildCount(); ++i) {
                View child = itemsLayout.getChildAt(i);
                if (child.getTag() != null) {
                    views.add(child);
                }
            }
            SharedPreferences orderPrefs = getContext().getSharedPreferences(PreferencesHelper.TRANSACTION_FIELDS_ORDER_CONTAINER, Context.MODE_PRIVATE);
            for (View child : views) {
                String field = child.getTag().toString();
                int position = orderPrefs.getInt(field, -1);
                if (position >= 0) {
                    itemsLayout.removeView(child);
                    itemsLayout.addView(child, position + 3); // Shifting because of "short" and "long" title fields and "line"
                }
            }
        }
    }
}
