package ru.alexeystarchikov.moneywallet.Dialogs;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.design.widget.TextInputEditText;
import android.support.v4.app.DialogFragment;
import android.support.v4.app.FragmentManager;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CompoundButton;
import android.widget.RadioButton;
import android.widget.Spinner;

import org.jetbrains.annotations.Contract;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.reactivex.Observable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;

public class CategoryDialogFragment extends DialogFragment {

    private static final String ARG_CATEGORY_ID = CategoryDialogFragment.class.getName() + ".CATEGORY_ID";

    public static Observable<Category> edit(FragmentManager fragmentManager, int categoryId) {
        return Observable.create(source -> {
            CategoryDialogFragment fragment = new CategoryDialogFragment();
            Bundle args = new Bundle();
            if (categoryId > 0) {
                args.putInt(ARG_CATEGORY_ID, categoryId);
            }
            fragment.setArguments(args);
            fragment.show(fragmentManager, "CategoryEditDialog");
            fragment.setOnCategoryDialogListener(category -> {
                if (category != null) {
                    source.onNext(category);
                }
                source.onComplete();
            });
        });
    }

    private interface OnCategoryDialogListener {
        void onCategoryDialogListener(Category category);
    }

    private OnCategoryDialogListener mListener;

    void setOnCategoryDialogListener(OnCategoryDialogListener listener) {
        mListener = listener;
    }

    private void raiseCategory(Category category) {
        if (mListener != null) {
            mListener.onCategoryDialogListener(category);
        }
    }

    @Inject
    MoneyWalletDatabase mDatabase;
    @BindView(R.id.category_name)
    TextInputEditText mNameInput;
    @BindView(R.id.category_description)
    TextInputEditText mDescriptionInput;
    @BindView(R.id.category_type_income)
    RadioButton mIncomeRadioButton;
    @BindView(R.id.category_type_expense)
    RadioButton mExpenseRadioButton;
    @BindView(R.id.category_type_subcategory_of)
    RadioButton mSubcategoryRadioButton;
    @BindView(R.id.category_parent_category)
    Spinner mCategoriesSpinner;
    private Unbinder mUnbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
    }

    @NonNull
    @Override
    @SuppressWarnings("InflateParams")
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_category, null, false);

        mUnbinder = ButterKnife.bind(this, view);
        setupDialog();

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setCancelable(false)
                .setOnCancelListener(dialogInterface -> raiseCategory(null))
                .setPositiveButton(R.string.dialog_save, null)
                .setNegativeButton(R.string.dialog_cancel, null)
                .setTitle(R.string.category_new_category)
                .setView(view)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> {
                raiseCategory(null);
                dialogInterface.dismiss();
            });
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                Category category = saveCategory();
                if (category != null) {
                    raiseCategory(category);
                    dialogInterface.dismiss();
                }
            });
        });
        dialog.setCanceledOnTouchOutside(false);

        return dialog;
    }

    @Override
    public void onDestroyView() {
        mUnbinder.unbind();

        super.onDestroyView();
    }

    private void setupDialog() {
        RxTextView.textChanges(mNameInput).subscribe(text -> mNameInput.setError(null));
        mCategoriesSpinner.setEnabled(false);
        mIncomeRadioButton.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean checked) {
                if (checked) {
                    mCategoriesSpinner.setEnabled(false);
                }
            }
        });
        mExpenseRadioButton.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean checked) {
                if (checked) {
                    mCategoriesSpinner.setEnabled(false);
                }
            }
        });
        mSubcategoryRadioButton.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean checked) {
                if (checked) {
                    mCategoriesSpinner.setEnabled(true);
                }
            }
        });
        mDatabase.getCategoryDao().getAll().observe(this, categories -> {
            if (categories != null && getContext() != null) {
                ArrayAdapter<String> categoriesAdapter = new ArrayAdapter<>(
                        getContext(),
                        android.R.layout.simple_list_item_1
                );
                for (Category category : categories) {
                    categoriesAdapter.add(category.getFullName());
                }
                mCategoriesSpinner.setAdapter(categoriesAdapter);
            }
        });
    }

    @Nullable
    @Contract(pure = true)
    private Category saveCategory() {
        if (TextUtils.isEmpty(mNameInput.getText().toString())) {
            mNameInput.setError(getString(R.string.category_name_empty_error));
            return null;
        } else {
            mNameInput.setError(null);
        }

        Category category = new Category(mNameInput.getText().toString());
        String description = mDescriptionInput.getText().toString();
        if (!TextUtils.isEmpty(description)) {
            category.setDescription(description);
        }
        category.setId((int) mDatabase.getCategoryDao().add(category));
        return category;
    }

}
