package ru.alexeystarchikov.moneywallet;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.preference.PreferenceManager;
import androidx.annotation.NonNull;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;

import com.google.android.material.textfield.TextInputEditText;

import java.math.BigDecimal;

import javax.inject.Inject;

import androidx.fragment.app.DialogFragment;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.CategorySelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ProjectSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;

public class SplitEditDialogFragment extends DialogFragment {

    private static final String ARG_SPLIT_ID = SplitEditDialogFragment.class.getName() + ".SPLIT_ID";
    private static final String ARG_CATEGORY_ID = SplitEditDialogFragment.class.getName() + ".CATEGORY_ID";
    private static final String ARG_PROJECT_ID = SplitEditDialogFragment.class.getName() + ".PROJECT_ID";
    private static final String ARG_AMOUNT = SplitEditDialogFragment.class.getName() + ".AMOUNT";
    private static final String ARG_MEMO = SplitEditDialogFragment.class.getName() + ".MEMO";
    private static final String ARG_CURRENCY_ID = SplitEditDialogFragment.class.getName() + ".CURRENCY_ID";
    private static final String ARG_NEW_SPLIT = SplitEditDialogFragment.class.getName() + ".NEW_SPLIT";
    private static final String FIELD_HAS_CHANGED = "HAS_CHANGED";

    public static SplitEditDialogFragment newInstance(Split split, int currencyId) {
        SplitEditDialogFragment fragment = new SplitEditDialogFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_NEW_SPLIT, split == null);
        if (split != null) {
            if (split.getId() > 0) {
                args.putInt(ARG_SPLIT_ID, split.getId());
            }
            if (split.getCategoryId() != null) {
                args.putInt(ARG_CATEGORY_ID, split.getCategoryId());
            }
            if (split.getProjectId() != null) {
                args.putInt(ARG_PROJECT_ID, split.getProjectId());
            }
            args.putSerializable(ARG_AMOUNT, split.getAmount());
            if (split.getMemo() != null && split.getMemo().trim().length() > 0) {
                args.putSerializable(ARG_MEMO, split.getMemo().trim());
            }
        }
        args.putInt(ARG_CURRENCY_ID, currencyId);
        fragment.setArguments(args);
        return fragment;
    }

    public static SplitEditDialogFragment newInstance(Integer categoryId, Integer projectId, BigDecimal amount,
                                                      String memo, int currencyId) {
        SplitEditDialogFragment fragment = new SplitEditDialogFragment();
        Bundle args = new Bundle();
        if (categoryId != null) {
            args.putInt(ARG_CATEGORY_ID, categoryId);
        }
        if (projectId != null) {
            args.putInt(ARG_PROJECT_ID, projectId);
        }
        if (amount != null) {
            args.putSerializable(ARG_AMOUNT, amount);
        }
        if (memo != null && memo.trim().length() > 0) {
            args.putSerializable(ARG_MEMO, memo.trim());
        }
        args.putInt(ARG_CURRENCY_ID, currencyId);
        fragment.setArguments(args);
        return fragment;
    }

    private boolean mHasChanged;
    private Split mSplit;
    private Currency mCurrency;
    private CompositeDisposable mDisposable = new CompositeDisposable();
    @Inject
    MoneyWalletDatabase mDatabase;

    public interface SplitEditDialogListener {
        void onSplitEdit(Split split);
    }

    private SplitEditDialogListener mDialogListener;

    public void setDialogListener(SplitEditDialogListener listener) {
        mDialogListener = listener;
    }

    @NonNull
    @Override
    @SuppressWarnings("InflateParams")
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }

        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_split_edit, null);
        boolean isNewSplit = getArguments() != null &&
                getArguments().containsKey(ARG_NEW_SPLIT) &&
                getArguments().getBoolean(ARG_NEW_SPLIT);
        setupDialog(view, savedInstanceState != null ? savedInstanceState : getArguments(), savedInstanceState == null);

        return new AlertDialog.Builder(getContext())
                .setTitle(isNewSplit ? R.string.new_split_title : R.string.edit_split_title)
                .setCancelable(true)
                .setPositiveButton(R.string.dialog_ok, (dialogInterface, which) -> {
                    if (mDialogListener != null && mHasChanged) {
                        mDialogListener.onSplitEdit(mSplit);
                    }
                    dialogInterface.dismiss();
                })
                .setNegativeButton(R.string.dialog_cancel, (dialogInterface, which) -> dialogInterface.dismiss())
                .setView(view)
                .create();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (mSplit != null) {
            if (mSplit.getId() > 0) {
                outState.putInt(ARG_SPLIT_ID, mSplit.getId());
            }
            if (mSplit.getCategoryId() != null) {
                outState.putInt(ARG_CATEGORY_ID, mSplit.getCategoryId());
            }
            if (mSplit.getProjectId() != null) {
                outState.putInt(ARG_PROJECT_ID, mSplit.getProjectId());
            }
            outState.putSerializable(ARG_AMOUNT, mSplit.getAmount());
            if (mSplit.getMemo() != null && mSplit.getMemo().trim().length() > 0) {
                outState.putString(ARG_MEMO, mSplit.getMemo().trim());
            }
        }
        outState.putBoolean(FIELD_HAS_CHANGED, mHasChanged);
        outState.putInt(ARG_CURRENCY_ID, mCurrency.getId());
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mDisposable.dispose();
    }

    private Button mCategoryButton;
    private Button mProjectButton;
    private Button mAmountButton;
    private TextInputEditText mMemoEditText;

    private void setupDialog(View dialogView, Bundle bundle, boolean initial) {
        if (bundle.containsKey(ARG_SPLIT_ID)) {
            mSplit = mDatabase.getTransactionDao().getSplit(bundle.getInt(ARG_SPLIT_ID));
        } else {
            mSplit = new Split();
        }
        mCurrency = mDatabase.getCurrencyDao().get(bundle.getInt(ARG_CURRENCY_ID));
        if (bundle.containsKey(ARG_CATEGORY_ID)) {
            mSplit.setCategoryId(bundle.getInt(ARG_CATEGORY_ID));
        }
        if (bundle.containsKey(ARG_PROJECT_ID)) {
            mSplit.setProjectId(bundle.getInt(ARG_PROJECT_ID));
        }
        if (bundle.containsKey(ARG_AMOUNT)) {
            mSplit.setAmount((BigDecimal) bundle.getSerializable(ARG_AMOUNT));
        }
        if (bundle.containsKey(ARG_MEMO)) {
            mSplit.setMemo(bundle.getString(ARG_MEMO));
        }
        mHasChanged = bundle.getBoolean(FIELD_HAS_CHANGED, false) || (initial && bundle.containsKey(ARG_AMOUNT));

        mCategoryButton = dialogView.findViewById(R.id.split_edit_category);
        if (mSplit.getCategoryId() != null) {
            mCategoryButton.setText(
                    mDatabase.getCategoryDao().get(mSplit.getCategoryId()).getFullName()
            );
        } else {
            mCategoryButton.setText(R.string.EmptyText);
        }
        mCategoryButton.setOnClickListener(v -> {
            CategorySelectionDialogFragment fragment =
                    CategorySelectionDialogFragment.newInstance(mSplit.getCategoryId());
            fragment.setOnCategorySelectionDialogListener(new CategorySelectionDialogFragment.CategorySelectionDialogListener() {
                @Override
                public void onCategorySelected(Category category) {
                    mCategoryButton.setText(category.getFullName());
                    mSplit.setCategoryId(category.getId());
                    mHasChanged = true;
                    if (PreferenceManager.getDefaultSharedPreferences(getContext())
                            .getBoolean("auto_correct_amount", true)) {
                        if (category.isIncome()) {
                            mSplit.setAmount(mSplit.getAmount().abs());
                        } else {
                            mSplit.setAmount(mSplit.getAmount().abs().negate());
                        }
                        updateAmount();
                    }
                }

                @Override
                public void onAccountSelected(Account account) {

                }
            });
            if (getFragmentManager() != null) {
                fragment.show(getFragmentManager(), "Category");
            }
        });
        dialogView.findViewById(R.id.split_edit_category_clear).setOnClickListener(v -> {
            mCategoryButton.setText(R.string.EmptyText);
            mSplit.setCategoryId(null);
            mHasChanged = true;
        });

        mProjectButton = dialogView.findViewById(R.id.split_edit_project);
        if (mSplit.getProjectId() != null) {
            mProjectButton.setText(
                    mDatabase.getProjectDao().get(mSplit.getProjectId()).getFullName()
            );
        } else {
            mProjectButton.setText(R.string.EmptyText);
        }
        mProjectButton.setOnClickListener(v -> {
            ProjectSelectionDialogFragment fragment =
                    ProjectSelectionDialogFragment.newInstance(mSplit.getProjectId());
            fragment.setOnProjectSelectionDialogListener(project -> {
                mProjectButton.setText(project.getFullName());
                mSplit.setProjectId(project.getId());
                mHasChanged = true;
            });
            if (getFragmentManager() != null) {
                fragment.show(getFragmentManager(), "Project");
            }
        });
        dialogView.findViewById(R.id.split_edit_project_clear).setOnClickListener(v -> {
            mProjectButton.setText(R.string.EmptyText);
            mSplit.setProjectId(null);
            mHasChanged = true;
        });

        mAmountButton = dialogView.findViewById(R.id.split_edit_amount);
        updateAmount();
        mAmountButton.setOnClickListener(v -> {
            Category category = mSplit.getCategoryId() != null ?
                    mDatabase.getCategoryDao().get(mSplit.getCategoryId()) :
                    null;
            boolean negative;
            if (mSplit.getAmount().compareTo(BigDecimal.ZERO) == 0) {
                negative = category == null || !category.isIncome();
            } else {
                negative = mSplit.getAmount().compareTo(BigDecimal.ZERO) < 0;
            }
            AmountDialogFragment dialog = AmountDialogFragment.newInstance(mSplit.getAmount(), mCurrency, negative);
            dialog.setAmountDialogListener(amount -> {
                mSplit.setAmount(amount);
                updateAmount();
                mHasChanged = true;
            });
            if (getActivity() != null) {
                dialog.show(getActivity().getSupportFragmentManager(), "AmountEditDialog");
            }
        });

        mMemoEditText = dialogView.findViewById(R.id.split_edit_memo);
        mMemoEditText.setText(mSplit.getMemo());
        mDisposable.add(RxTextView.textChanges(mMemoEditText).distinctUntilChanged().subscribe(text -> {
            if (StringUtils.textChanged(mMemoEditText.getText(), text)) {
                mSplit.setMemo(text);
                mHasChanged = true;
            }
        }));
    }

    private void updateAmount() {
        if (mAmountButton != null) {
            mAmountButton.setText(mCurrency.amountToText(mSplit.getAmount()));
        }
    }

}
