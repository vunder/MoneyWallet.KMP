package ru.alexeystarchikov.moneywallet;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.DialogFragment;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.support.v7.widget.SearchView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Category;

import static android.support.v4.content.ContextCompat.getColor;

/**
 * Created by alexe on 18.11.2017.
 */

public class CategorySelectionDialogFragment extends DialogFragment {

    private static final String ARG_CATEGORY_ID = CategorySelectionDialogFragment.class.getName() + ".CATEGORY_ID";

    private CategorySelectionDialogFragment.CategorySelectionDialogListener mCategorySelectionDialogListener;
    private RecyclerView mCategoryRecyclerView;
    private SearchView mSearchView;
    private CategorySelectionDialogFragment.CategoryAdapter mAdapter;

    public interface CategorySelectionDialogListener {
        void onCategorySelected(Category category);
    }

    public void setOnCategorySelectionDialogListener(CategorySelectionDialogFragment.CategorySelectionDialogListener listener) {
        mCategorySelectionDialogListener = listener;
    }

    public CategorySelectionDialogFragment() {
    }

    public static CategorySelectionDialogFragment newInstance(@Nullable Category category) {
        return newInstance(category.getId());
    }

    public static CategorySelectionDialogFragment newInstance(Integer categoryId) {
        CategorySelectionDialogFragment fragment = new CategorySelectionDialogFragment();
        Bundle args = new Bundle();
        if (categoryId != null && categoryId > 0) {
            args.putInt(ARG_CATEGORY_ID, categoryId);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_category_selection, null);
        setupDialog(view, savedInstanceState != null ? savedInstanceState : getArguments());

        return new AlertDialog.Builder(getActivity())
                .setCancelable(true)
                .setView(view)
                .create();
    }

    private void setupDialog(View dialogView, Bundle bundle) {
        mCategoryRecyclerView = dialogView.findViewById(R.id.recycler_view);
        mCategoryRecyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));
        mAdapter = new CategorySelectionDialogFragment.CategoryAdapter();
        mCategoryRecyclerView.setAdapter(mAdapter);
        MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getCategoryDao()
                .getAll()
                .observe(getActivity(), list -> {
                    mAdapter.setItems(list);
                    if (getArguments().containsKey(ARG_CATEGORY_ID)) {
                        int id = getArguments().getInt(ARG_CATEGORY_ID);
                        for (int i = 0; i < list.size(); ++i) {
                            if (list.get(i).getId() == id) {
                                mCategoryRecyclerView.scrollToPosition(i);
                                break;
                            }
                        }
                    }
                });
        mSearchView = dialogView.findViewById(R.id.search_view);
        mSearchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                queryCategories(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                queryCategories(newText);
                return true;
            }

            private void queryCategories(String searchText) {
                MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getCategoryDao()
                        .getAll("%" + searchText + "%")
                        .observe(getActivity(), list -> {
                            mAdapter.setItems(list);
                            if (getArguments().containsKey(ARG_CATEGORY_ID)) {
                                int id = getArguments().getInt(ARG_CATEGORY_ID);
                                for (int i = 0; i < list.size(); ++i) {
                                    if (list.get(i).getId() == id) {
                                        mCategoryRecyclerView.scrollToPosition(i);
                                        break;
                                    }
                                }
                            }
                        });
            }
        });
    }

    private void setSelectedCategory(Category category) {
        if (mCategorySelectionDialogListener != null) {
            mCategorySelectionDialogListener.onCategorySelected(category);
            dismiss();
        }
    }

    private class CategoryHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private TextView mNameTextView;
        private TextView mTypeTextView;
        private Category mCategory;

        public CategoryHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_simple_category, parent, false));

            itemView.setOnClickListener(this);
            mNameTextView = itemView.findViewById(R.id.category_name);
            mTypeTextView = itemView.findViewById(R.id.category_type);
        }


        public void bind(Category category) {
            mCategory = category;
            mNameTextView.setText(mCategory.getFullName());
            if (mCategory.isIncome()) {
                mTypeTextView.setText(R.string.category_type_income_short);
                mTypeTextView.setTextColor(getColor(getContext(), android.R.color.holo_green_dark));
            } else {
                mTypeTextView.setText(R.string.category_type_expense_short);
                mTypeTextView.setTextColor(getColor(getContext(), android.R.color.holo_red_light));
            }
        }

        @Override
        public void onClick(View view) {
            setSelectedCategory(mCategory);
        }

    }

    private class CategoryAdapter extends RecyclerView.Adapter<CategorySelectionDialogFragment.CategoryHolder> {

        private List<Category> mCategories = new ArrayList<>();

        public CategoryAdapter() {
        }

        @Override
        public int getItemCount() {
            return mCategories.size();
        }

        @Override
        public void onBindViewHolder(CategorySelectionDialogFragment.CategoryHolder holder, int position) {
            Category category = mCategories.get(position);
            holder.bind(category);
        }

        @Override
        public CategorySelectionDialogFragment.CategoryHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getActivity());
            return new CategorySelectionDialogFragment.CategoryHolder(layoutInflater, parent);
        }

        public void setItems(List<Category> categories) {
            mCategories.clear();
            mCategories.addAll(categories);
            notifyDataSetChanged();
        }
    }

}
