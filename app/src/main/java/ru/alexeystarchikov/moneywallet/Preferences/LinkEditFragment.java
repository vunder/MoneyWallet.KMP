package ru.alexeystarchikov.moneywallet.Preferences;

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
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.textfield.TextInputEditText;

import java.math.BigDecimal;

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

public class LinkEditFragment extends Fragment {
    public static LinkEditFragment newInstance() {
        LinkEditFragment fragment = new LinkEditFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Inject
    ViewModelProvider.Factory viewModelFactory;

    @BindView(R.id.short_title)
    TextInputEditText shortTitleEditText;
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

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_link_edit, container, false);
        unbinder = ButterKnife.bind(this, view);
        locationSwitch.setVisibility(View.GONE);

        FragmentActivity activity = getActivity();
        if (activity != null) {
            ((App) activity.getApplication()).getAppComponent().inject(this);
            if (viewModelFactory instanceof ViewModelFactory) {
                ((ViewModelFactory) viewModelFactory).clear();
            }
            viewModel = new ViewModelProvider(activity, viewModelFactory).get(TransactionEditViewModel.class);

            Bundle bundle = getActivity().getIntent().getExtras();
            if (bundle != null) {
                shortTitleEditText.setText(bundle.getString(LinksHelper.SHORT_TITLE));
                longTitleEditText.setText(bundle.getString(LinksHelper.LONG_TITLE));
                Transaction transaction = LinksHelper.bundleToTransaction(bundle);
                viewModel.init(0, false, false, false, Bundle.EMPTY);
                viewModel.initFromTransaction(transaction);
            }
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

    @OnClick(R.id.save_link)
    void saveLinkClick() {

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
