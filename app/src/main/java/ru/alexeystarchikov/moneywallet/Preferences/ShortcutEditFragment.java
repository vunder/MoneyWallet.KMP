package ru.alexeystarchikov.moneywallet.Preferences;

import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.OnClick;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dialogs.AccountSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.CategorySelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ProjectSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ReceiverSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel;
import ru.alexeystarchikov.moneywallet.ViewModels.ViewModelFactory;

public class ShortcutEditFragment extends Fragment {
    public static ShortcutEditFragment newInstance() {
        ShortcutEditFragment fragment = new ShortcutEditFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Inject
    ViewModelProvider.Factory viewModelFactory;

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
    Switch locationSwitch;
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

    private TransactionEditViewModel viewModel;
    private Unbinder unbinder;
    private String id;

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
                viewModel.initFromTransaction(transaction);
                id = ShortcutsHelper.getId(bundle);
            }
            if (StringUtils.isEmpty(id)) {
                id = Long.toString(Calendar.getInstance(Locale.getDefault()).getTime().getTime());
            }
        }

        if (savedInstanceState != null) {
            id = ShortcutsHelper.getId(savedInstanceState);
        }
        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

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
        AmountDialogFragment dialog = AmountDialogFragment.newInstance(amount, viewModel.getCurrency(), negative);
        dialog.setAmountDialogListener(viewModel::setAmount);
        dialog.show(getActivity().getSupportFragmentManager(), "AmountEditDialog");
    }

    @OnClick(R.id.transaction_edit_receiver)
    void receiverClick() {
        if (getActivity() == null)
            return;

        ReceiverSelectionDialogFragment fragment =
                ReceiverSelectionDialogFragment.newInstance(viewModel.getReceiver());
        fragment.setOnReceiverSelectionDialogListener(viewModel::setReceiver);
        fragment.show(getActivity().getSupportFragmentManager(), "Receiver");
    }

    @OnClick(R.id.transaction_edit_receiver_clear)
    void clearReceiverClick() {
        viewModel.clearReceiver();
    }

    @OnClick(R.id.transaction_edit_account)
    void accountClick() {
        AccountSelectionDialogFragment.select(getParentFragmentManager(), viewModel.getAccount().getId())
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
                transaction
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
}
