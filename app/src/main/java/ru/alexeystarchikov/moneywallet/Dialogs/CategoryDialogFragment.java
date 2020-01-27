package ru.alexeystarchikov.moneywallet.Dialogs;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.jetbrains.annotations.Contract;

import java.util.Date;
import java.util.List;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnItemSelected;
import butterknife.Unbinder;
import io.reactivex.Maybe;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.ViewModels.CategoriesViewModel;
import ru.alexeystarchikov.moneywallet.helpers.CategoryHelper;

public class CategoryDialogFragment extends DialogFragment {

    private static final String ARG_CATEGORY_ID = CategoryDialogFragment.class.getName() + ".CATEGORY_ID";

    public static Maybe<Category> edit(FragmentManager fragmentManager, int categoryId) {
        return Maybe.create(source -> {
            CategoryDialogFragment fragment = new CategoryDialogFragment();
            Bundle args = new Bundle();
            if (categoryId > 0) {
                args.putInt(ARG_CATEGORY_ID, categoryId);
            }
            fragment.setArguments(args);
            fragment.show(fragmentManager, "CategoryEditDialog" + new Date().getTime());
            fragment.setOnCategoryDialogListener(category -> {
                if (category != null) {
                    source.onSuccess(category);
                } else {
                    source.onComplete();
                }
            });
        });
    }

    private interface OnCategoryDialogListener {
        void onCategoryDialogListener(Category category);
    }

    private OnCategoryDialogListener mListener;

    private void setOnCategoryDialogListener(OnCategoryDialogListener listener) {
        mListener = listener;
    }

    private void raiseCategory(Category category) {
        if (mListener != null) {
            mListener.onCategoryDialogListener(category);
        }
    }

    @Inject
    ViewModelProvider.Factory mViewModelFactory;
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
    @BindView(R.id.category_type_group_layout)
    TextInputLayout mRadioGroupLayout;
    private Unbinder mUnbinder;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();
    private int mId;
    private CategoriesViewModel mViewModel;

    @OnItemSelected(R.id.category_parent_category)
    void parentCategorySelected() {
        mRadioGroupLayout.setError(null);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            mViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory).get(CategoriesViewModel.class);
        }
    }

    @NonNull
    @Override
    @SuppressWarnings("InflateParams")
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_category, null, false);

        mUnbinder = ButterKnife.bind(this, view);

        if (getArguments() != null) {
            mId = getArguments().getInt(ARG_CATEGORY_ID, 0);
        }

        setupDialog();

        if (mId > 0) {
            Category category = mDatabase.getCategoryDao().get(mId);
            mNameInput.setText(category.getName());
            mDescriptionInput.setText(category.getDescription());
            if (category.getParentId() == null) {
                if (category.isIncome()) {
                    mIncomeRadioButton.setChecked(true);
                } else {
                    mExpenseRadioButton.setChecked(true);
                }
            } else {
                mSubcategoryRadioButton.setChecked(true);
            }
        }

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setCancelable(false)
                .setOnCancelListener(dialogInterface -> raiseCategory(null))
                .setPositiveButton(R.string.dialog_save, null)
                .setNegativeButton(R.string.dialog_cancel, null)
                .setTitle(mId > 0 ? R.string.category_edit_category : R.string.category_new_category)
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

    @Override
    public void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    private void setupDialog() {
        mCompositeDisposable.add(
                RxTextView.textChanges(mNameInput).subscribe(text -> mNameInput.setError(null))
        );
        mCategoriesSpinner.setEnabled(false);
        mIncomeRadioButton.setOnCheckedChangeListener((compoundButton, checked) -> {
            if (checked) {
                mCategoriesSpinner.setEnabled(false);
                mIncomeRadioButton.setError(null);
                mExpenseRadioButton.setError(null);
                mRadioGroupLayout.setError(null);
            }
        });
        mExpenseRadioButton.setOnCheckedChangeListener((compoundButton, checked) -> {
            if (checked) {
                mCategoriesSpinner.setEnabled(false);
                mIncomeRadioButton.setError(null);
                mExpenseRadioButton.setError(null);
                mRadioGroupLayout.setError(null);
            }
        });
        mSubcategoryRadioButton.setOnCheckedChangeListener((compoundButton, checked) -> {
            if (checked) {
                mCategoriesSpinner.setEnabled(true);
                mIncomeRadioButton.setError(null);
                mExpenseRadioButton.setError(null);
                mRadioGroupLayout.setError(null);
            }
        });

        mViewModel.categoriesTree().removeObservers(this);
        mViewModel.categoriesTree().observe(this, categories -> {
            if (categories != null && getContext() != null) {
                CategoryAdapter adapter = new CategoryAdapter(getActivity(), R.layout.list_item_simple_category, R.id.category_name, categories);
                mCategoriesSpinner.setAdapter(adapter);
                mCategoriesSpinner.setSelected(false);
                if (mId > 0) {
                    Category category = mDatabase.getCategoryDao().get(mId);
                    if (category != null && category.getParentId() != null) {
                        category = mDatabase.getCategoryDao().get(category.getParentId());
                        if (category != null) {
                            mCategoriesSpinner.setSelection(categories.indexOf(category));
                        }
                    }
                }
            }
        });
    }

    @Nullable
    @Contract(pure = true)
    private Category saveCategory() {
        String name = mNameInput.getText() != null
                ? mNameInput.getText().toString()
                : "";
        if (StringUtils.isEmpty(name)) {
            mNameInput.setError(getString(R.string.category_name_empty_error));
            return null;
        } else {
            mNameInput.setError(null);
        }

        String description = mDescriptionInput.getText() != null
                ? mDescriptionInput.getText().toString()
                : "";
        boolean isIncome;
        Category parentCategory = null;

        if (mIncomeRadioButton.isChecked()) {
            isIncome = true;
        } else if (mExpenseRadioButton.isChecked()) {
            isIncome = false;
        } else if (mSubcategoryRadioButton.isChecked()) {
            parentCategory = (Category) mCategoriesSpinner.getSelectedItem();
            if (parentCategory.getId() == mId) {
                mRadioGroupLayout.setError(getString(R.string.category_same_subcategory_error));
                return null;
            } else {
                mRadioGroupLayout.setError(null);
            }
            isIncome = parentCategory.isIncome();
        } else {
            mIncomeRadioButton.setError("Set any type!!!");
            mExpenseRadioButton.setError("Set any type!!!");
            mRadioGroupLayout.setError("Set any type!!!");
            return null;
        }

        Category category;

        if (mId > 0) {
            category = mDatabase.getCategoryDao().get(mId);
        } else {
            category = new Category(name, isIncome, parentCategory);
        }
        category.setName(name);
        if (parentCategory != null) {
            List<Category> allCategories = mDatabase.getCategoryDao().all();
            category.setFullName(CategoryHelper.getFullName(category, allCategories));
            category.setParentId(parentCategory.getId());
        } else {
            category.setFullName(name);
            category.setParentId(null);
        }
        if (!StringUtils.isEmpty(description)) {
            category.setDescription(description);
        } else {
            category.setDescription(null);
        }

        if (mId > 0) {
            mViewModel.update(category);
        } else {
            category.setId((int) mDatabase.getCategoryDao().add(category));
        }
        return category;
    }

    private class CategoryAdapter extends ArrayAdapter<Category> {

        CategoryAdapter(Activity context, int resourceId, int textViewId, List<Category> list) {
            super(context, resourceId, textViewId, list);
            mInflater = context.getLayoutInflater();
        }

        private LayoutInflater mInflater;

        @NonNull
        @Override
        public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
            return getRowView(position, convertView, parent, true);
        }

        @Override
        public View getDropDownView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
            return getRowView(position, convertView, parent, false);
        }

        private View getRowView(int position, View convertView, ViewGroup parent, boolean fullName) {
            Holder holder;
            if (convertView == null) {
                convertView = mInflater.inflate(R.layout.list_item_simple_category_with_margins, parent, false);
                holder = new Holder();
                holder.nameTextView = convertView.findViewById(R.id.category_name);
                holder.typeTextView = convertView.findViewById(R.id.category_type);
                convertView.setTag(holder);
            } else {
                holder = (Holder) convertView.getTag();
            }
            Category category = getItem(position);
            if (category != null) {
                if (fullName) {
                    holder.nameTextView.setText(category.getFullName());
                } else {
                    holder.nameTextView.setText(category.getName());
                }
                holder.typeTextView.setText(category.isIncome() ?
                        R.string.category_type_income_short :
                        R.string.category_type_expense_short);
                holder.typeTextView.setTextColor(getResources().getColor(category.isIncome() ?
                        R.color.amountPositive :
                        R.color.amountNegative
                ));
            }
            return convertView;
        }

        private class Holder {
            TextView nameTextView;
            TextView typeTextView;
        }

    }

}
