package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dialogs.CategoryDialogFragment;
import ru.alexeystarchikov.moneywallet.models.Category;
import ru.alexeystarchikov.moneywallet.ViewModels.CategoriesViewModel;

public class CategoriesCatalogFragment extends Fragment {

    public static CategoriesCatalogFragment newInstance() {
        CategoriesCatalogFragment fragment = new CategoriesCatalogFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    public CategoriesCatalogFragment() {
        // Required empty public constructor
    }

    @Inject
    ViewModelProvider.Factory viewModelFactory;
    @BindView(R.id.category_recycler_view)
    RecyclerView recyclerView;
    @BindView(R.id.categories_add_category)
    FloatingActionButton fab;

    private CategoriesViewModel viewModel;
    private Unbinder unbinder;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            viewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(CategoriesViewModel.class);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_catalogs_categories, container, false);

        unbinder = ButterKnife.bind(this, view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        CategoriesAdapter adapter = new CategoriesAdapter();
        recyclerView.setAdapter(adapter);
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE)
                    fab.show();
                super.onScrollStateChanged(recyclerView, newState);
            }

            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0 || dy < 0 && fab.isShown())
                    fab.hide();
            }
        });

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        CategoriesAdapter adapter = (CategoriesAdapter) recyclerView.getAdapter();
        if (adapter != null) {
            viewModel.categoriesTree().observe(getViewLifecycleOwner(), adapter::setItems);
        }
    }

    @Override
    public void onDestroyView() {
        if (unbinder != null) {
            unbinder.unbind();
        }
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    @Override
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        int position;
        CategoriesAdapter adapter = (CategoriesAdapter) recyclerView.getAdapter();
        if (adapter != null) {
            try {
                position = adapter.getPosition();
                if (position >= 0) {
                    Category category = adapter.mCategories.get(position);
                    switch (item.getItemId()) {
                        case R.id.category_item_menu_edit:
                            mCompositeDisposable.add(CategoryDialogFragment.edit(getParentFragmentManager(), category.getId()).subscribe(o -> {
                            }));
                            return true;
                        case R.id.category_item_menu_delete:
                            if (getContext() != null) {
                                new AlertDialog.Builder(getContext())
                                        .setTitle(R.string.category_delete_title)
                                        .setMessage(getString(R.string.category_delete_message, category.getName()))
                                        .setNegativeButton(R.string.dialog_no, null)
                                        .setPositiveButton(R.string.category_delete, (dialog, which) -> viewModel.delete(category))
                                        .setCancelable(true)
                                        .show();
                            }
                            return true;
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return super.onContextItemSelected(item);
    }

    @OnClick(R.id.categories_add_category)
    void addCategory() {
        mCompositeDisposable.add(CategoryDialogFragment.edit(getParentFragmentManager(), 0).subscribe());
    }

    private class CategoryHolder extends RecyclerView.ViewHolder
            implements View.OnCreateContextMenuListener {

        private TextView mNameTextView;
        private TextView mTypeTextView;

        CategoryHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_category, parent, false));

            itemView.setOnCreateContextMenuListener(this);
            mNameTextView = itemView.findViewById(R.id.category_name);
            mTypeTextView = itemView.findViewById(R.id.category_type);
        }

        public void bind(Category category) {
            mNameTextView.setText(category.getName());
            mTypeTextView.setText(category.isIncome() ?
                    R.string.category_type_income_short :
                    R.string.category_type_expense_short);
            mTypeTextView.setTextColor(getResources().getColor(category.isIncome() ?
                    R.color.amountPositive :
                    R.color.amountNegative
            ));
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view, ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (getActivity() != null) {
                MenuInflater inflater = getActivity().getMenuInflater();
                inflater.inflate(R.menu.context_menu_category_item, contextMenu);
            }
        }
    }

    private class CategoriesAdapter extends RecyclerView.Adapter<CategoryHolder> {
        private List<Category> mCategories = new ArrayList<>();
        private int mPosition;

        public int getPosition() {
            return mPosition;
        }

        public void setPosition(int value) {
            mPosition = value;
        }

        @Override
        public int getItemCount() {
            return mCategories.size();
        }

        @Override
        public void onBindViewHolder(@NonNull CategoryHolder holder, int position) {
            Category category = mCategories.get(position);
            holder.bind(category);
            holder.itemView.setOnLongClickListener(v -> {
                setPosition(holder.getBindingAdapterPosition());
                return false;
            });
        }

        @NonNull
        @Override
        public CategoryHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new CategoryHolder(layoutInflater, parent);
        }

        void setItems(List<Category> categories) {
//            DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new MyDiffCallback(categories, mCategories));
//            diffResult.dispatchUpdatesTo(this);
            mCategories.clear();
            mCategories.addAll(categories);
            notifyDataSetChanged();
        }

//        private class MyDiffCallback extends DiffUtil.Callback {
//
//            List<Category> mOldItems;
//            List<Category> mNewItems;
//
//            MyDiffCallback(List<Category> newPersons, List<Category> oldPersons) {
//                this.mNewItems = newPersons;
//                this.mOldItems = oldPersons;
//            }
//
//            @Override
//            public int getOldListSize() {
//                return mOldItems != null ? mOldItems.size() : 0;
//            }
//
//            @Override
//            public int getNewListSize() {
//                return mNewItems != null ? mNewItems.size() : 0;
//            }
//
//            @Override
//            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
//                return mOldItems.get(oldItemPosition).getId() == mNewItems.get(newItemPosition).getId();
//            }
//
//            @Override
//            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
//                return mOldItems.get(oldItemPosition).getFullName()
//                        .equals(mNewItems.get(newItemPosition).getFullName());
//            }
//
//            @Nullable
//            @Override
//            public Object getChangePayload(int oldItemPosition, int newItemPosition) {
//                //you can return particular field for changed item.
//                return super.getChangePayload(oldItemPosition, newItemPosition);
//            }
//
//        }
    }
}
