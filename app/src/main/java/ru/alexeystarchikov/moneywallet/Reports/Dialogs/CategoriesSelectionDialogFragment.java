package ru.alexeystarchikov.moneywallet.Reports.Dialogs;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;
import androidx.recyclerview.selection.ItemDetailsLookup;
import androidx.recyclerview.selection.SelectionPredicates;
import androidx.recyclerview.selection.SelectionTracker;
import androidx.recyclerview.selection.StableIdKeyProvider;
import androidx.recyclerview.selection.StorageStrategy;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.Maybe;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.CategoryHelper;

public class CategoriesSelectionDialogFragment extends DialogFragment {
    public static Maybe<Object> select(FragmentManager fragmentManager) {
        return Maybe.create(s -> {
            CategoriesSelectionDialogFragment dialog = new CategoriesSelectionDialogFragment();
            Bundle args = new Bundle();
            dialog.setArguments(args);
            dialog.mOkListener = v -> {
                dialog.saveState();
                s.onSuccess(new Object());
            };
            dialog.mCancelListener = v -> s.onComplete();
            dialog.mNoneSelected = none -> {
                if (dialog.getDialog() != null) {
                    Button button = ((AlertDialog) dialog.getDialog()).getButton(AlertDialog.BUTTON_POSITIVE);
                    if (button != null) {
                        button.setEnabled(!none);
                    }
                }
            };
            dialog.show(fragmentManager, "ReportCategoriesEditDialog" + new Date().getTime());
        });
    }

    private interface NoneSelected {
        void noneSelected(boolean none);
    }

    private NoneSelected mNoneSelected;

    private View.OnClickListener mOkListener;
    private View.OnClickListener mCancelListener;

    @Inject
    MoneyWalletDatabase mDatabase;
    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    private CustomReportViewModel mViewModel;
    private boolean mIncludeEmptyCategory;
    private SelectionTracker<Long> mTracker;
    private List<Category> mItems;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();
    private Unbinder mUnbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            ReportsViewModel reportsViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory).get(ReportsViewModel.class);
            ReportPresenter presenter = reportsViewModel.getSelectedReport().getValue();
            if (presenter != null) {
                mViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory).get(presenter.ReportType);
                mViewModel.setPresenter(presenter, getActivity());
                mIncludeEmptyCategory = mViewModel.getConfiguration().considerEmptyCategory();
            }
        }
    }

    @NonNull
    @Override
    @SuppressLint("InflateParams")
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_report_category_selection, null);
        mUnbinder = ButterKnife.bind(this, view);
        setupDialog(view);

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .setTitle(R.string.report_settings_categories)
                .setNegativeButton(R.string.dialog_cancel, (di, what) -> mCancelListener.onClick(null))
                .setPositiveButton(R.string.dialog_ok, (di, what) -> mOkListener.onClick(null));

        return builder.create();
    }

    @Override
    public void onDestroyView() {
        mUnbinder.unbind();
        mCompositeDisposable.dispose();
        super.onDestroyView();
    }

    @OnCheckedChanged(R.id.includeEmptyCategory)
    void includeEmptyCategoryChecked(boolean checked) {
        mIncludeEmptyCategory = checked;
        raiseNoneSelected();
    }

    @OnClick({R.id.checkAll, R.id.uncheckAll})
    void checkUncheckAll(Button button) {
        if (mTracker != null) {
            if (button.getId() == R.id.uncheckAll) {
                mTracker.clearSelection();
            } else if (button.getId() == R.id.checkAll) {
                for (int i = 0; i < mItems.size(); ++i) {
                    mTracker.select((long) i);
                }
            }
        }
        raiseNoneSelected();
    }

    private void raiseNoneSelected() {
        if (mNoneSelected != null) {
            mNoneSelected.noneSelected(!mIncludeEmptyCategory && (mTracker == null || !mTracker.hasSelection()));
        }
    }

    private void setupDialog(View view) {
        CheckBox checkBox = view.findViewById(R.id.includeEmptyCategory);
        checkBox.setChecked(mIncludeEmptyCategory);

        RecyclerView recyclerView = view.findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        CategoryAdapter adapter = new CategoryAdapter();
        recyclerView.setAdapter(adapter);
        mDatabase.getCategoryDao()
                .hasItems()
                .observe(this, has -> {
                    if (has) {
                        mDatabase.getCategoryDao()
                                .getAll()
                                .observe(this, list -> {
                                    if (list != null) {
                                        mItems = list;
                                        adapter.setItems(list);

                                        mTracker = new SelectionTracker.Builder<>(
                                                "mySelection",
                                                recyclerView,
                                                new StableIdKeyProvider(recyclerView),
                                                new CategoryDetailsLookup(recyclerView),
                                                StorageStrategy.createLongStorage())
                                                .withSelectionPredicate(SelectionPredicates.createSelectAnything())
                                                .build();
                                        int[] ids = mViewModel.getConfiguration().getCategories();
                                        if (ids != null) {
                                            for (Category category : list) {
                                                if (category != null) {
                                                    int i = 0;
                                                    while (i < ids.length) {
                                                        if (category.getId() == ids[i]) {
                                                            mTracker.select((long) list.indexOf(category));
                                                            break;
                                                        }
                                                        ++i;
                                                    }
                                                }
                                            }
                                        } else {
                                            for (long i = 0; i < list.size(); ++i) {
                                                mTracker.select(i);
                                            }
                                        }
                                        mTracker.addObserver(new SelectionTracker.SelectionObserver() {
                                            @Override
                                            public void onSelectionChanged() {
                                                raiseNoneSelected();
                                            }
                                        });
                                        adapter.setTracker(mTracker);
                                    }
                                });
                    } else {
                        List<Category> list = new ArrayList<>();
                        adapter.setItems(list);
                        raiseNoneSelected();
                    }
                });

//        SearchView searchView = view.findViewById(R.id.search_view);
//        mCompositeDisposable.add(RxSearchView.queryTextChangeEvents(searchView)
//                .debounce(Settings.SEARCH_DELAY, TimeUnit.MILLISECONDS)
//                .distinctUntilChanged()
//                .subscribeOn(Schedulers.io())
//                .observeOn(AndroidSchedulers.mainThread())
//                .subscribe());
    }

    private void saveState() {
        if (mTracker != null) {
            ArrayList<Integer> ids = new ArrayList<>();
            for (long pos : mTracker.getSelection()) {
                ids.add(mItems.get((int) pos).getId());
            }
            if (ids.size() != mItems.size()) {
                //Selected some categories
                int[] ids_array = new int[ids.size()];
                for (int i = 0; i < ids.size(); ++i) {
                    ids_array[i] = ids.get(i);
                }
                mViewModel.getConfiguration().setCategories(ids_array);
            } else {
                //Selected all categories
                mViewModel.getConfiguration().setCategories(null);
            }
        }

        mViewModel.getConfiguration().setConsiderEmptyCategory(mIncludeEmptyCategory);
    }

    //    private class CategoryKeyProvider extends ItemKeyProvider<Long> {
//
//        private List<Category> mItems;
//
//        CategoryKeyProvider(List<Category> items) {
//            super(1);
//            mItems = items;
//        }
//
//        @Nullable
//        @Override
//        public Long getKey(int position) {
//            return mItems.get(position).getId();
//        }
//
//        @Override
//        public int getPosition(@NonNull Long key) {
//            int i = 0;
//            while (i < mItems.size()) {
//                Category item = mItems.get(i);
//                if (item.getId() == key) {
//                    return i;
//                } else {
//                    ++i;
//                }
//            }
//            return -1;
//        }
//    }

    private class CategoryHolder extends RecyclerView.ViewHolder {

        private CheckBox mCheckBox;
        private TextView mNameTextView;

        CategoryHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_report_category, parent, false));

            mCheckBox = itemView.findViewById(R.id.checkBox);
            mNameTextView = itemView.findViewById(R.id.category_name);
        }

        public void bind(Category category, int level, boolean isActivated) {
            mNameTextView.setText(String.format("%s%s", new String(new char[level * 5]).replace('\0', ' '), category.getName()));
            mCheckBox.setChecked(isActivated);
        }

        ItemDetailsLookup.ItemDetails<Long> getItemDetails() {
            return new ItemDetailsLookup.ItemDetails<Long>() {
                @Override
                public int getPosition() {
                    return getAdapterPosition();
                }

                @Override
                public Long getSelectionKey() {
                    return (long) getAdapterPosition();
                }

                @Override
                public boolean inSelectionHotspot(@NonNull MotionEvent e) {
                    return true;
                }

                @Override
                public boolean inDragRegion(@NonNull MotionEvent e) {
                    return false;
                }
            };
        }

    }

    private class CategoryDetailsLookup extends ItemDetailsLookup<Long> {
        private RecyclerView mRecyclerView;

        CategoryDetailsLookup(RecyclerView recyclerView) {
            mRecyclerView = recyclerView;
        }

        @Nullable
        @Override
        public ItemDetails<Long> getItemDetails(@NonNull MotionEvent e) {
            View view = mRecyclerView.findChildViewUnder(e.getX(), e.getY());
            if (view != null) {
                return ((CategoryHolder) mRecyclerView.getChildViewHolder(view)).getItemDetails();
            }
            return null;
        }
    }

    private class CategoryAdapter extends RecyclerView.Adapter<CategoryHolder> {

        private List<CategoryItem> mCategories = new ArrayList<>();
        private SelectionTracker<Long> mTracker;

        CategoryAdapter() {
            setHasStableIds(true);
        }

        void setTracker(SelectionTracker<Long> tracker) {
            mTracker = tracker;
        }

        @Override
        public int getItemCount() {
            return mCategories.size();
        }

        @Override
        public void onBindViewHolder(@NonNull CategoryHolder holder, int position) {
            CategoryItem category = mCategories.get(position);

            if (mTracker != null) {
                holder.bind(category.Category, category.Level, mTracker.isSelected((long) position));
            }
        }

        @NonNull
        @Override
        public CategoryHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new CategoryHolder(layoutInflater, parent);
        }

        void setItems(List<Category> categories) {
            MyDiffCallback callback = new MyDiffCallback(categories, mCategories);
            DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(callback);
            diffResult.dispatchUpdatesTo(this);

            mCategories = callback.getCategories();
            // notifyItemRangeChanged(0, mCategories.size());
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        public class CategoryItem {
            public Category Category;
            int Level;

            private CategoryItem(Category category, int level) {
                this.Category = category;
                this.Level = level;
            }
        }

        private class MyDiffCallback extends DiffUtil.Callback {

            private static final int MAX_PARENT_LEVEL = 128;

            List<CategoryItem> oldCategories;
            List<CategoryItem> newCategories;

            MyDiffCallback(List<Category> newCategories, List<CategoryItem> oldItems) {
                List<CategoryItem> newItems = new ArrayList<>();
                Collections.sort(newCategories, (c1, c2) -> {
                    int i1 = c1.isIncome() ? 0 : 1;
                    int i2 = c2.isIncome() ? 0 : 1;
                    String s1 = !StringUtils.isEmpty(c1.getFullName()) ? c1.getFullName() : CategoryHelper.getFullName(c1, newCategories);
                    String s2 = !StringUtils.isEmpty(c2.getFullName()) ? c2.getFullName() : CategoryHelper.getFullName(c2, newCategories);
                    return (i1 - i2) * 1000 + s1.compareTo(s2);
                });
                for (int i = 0; i < newCategories.size(); ++i) {
                    if (newCategories.get(i).getParentId() == null) {
                        fillCategories(newCategories.get(i), 0, newCategories, newItems);
                    }
                }

                this.newCategories = newItems;
                this.oldCategories = oldItems;
            }

            private void fillCategories(Category item, int level, List<Category> categories, List<CategoryItem> results) {
                if (level > MAX_PARENT_LEVEL) {
                    return;
                }
                results.add(new CategoryItem(item, level));
                for (Category subItem : categories) {
                    if (subItem.getParentId() != null && subItem.getParentId().equals(item.getId())) {
                        fillCategories(subItem, level + 1, categories, results);
                    }
                }
            }
    
            public List<CategoryItem> getCategories() {
                return this.newCategories;
            }

            @Override
            public int getOldListSize() {
                return oldCategories != null ? oldCategories.size() : 0;
            }

            @Override
            public int getNewListSize() {
                return newCategories != null ? newCategories.size() : 0;
            }

            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                return oldCategories.get(oldItemPosition).Category.getId() == newCategories.get(newItemPosition).Category.getId();
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                return oldCategories.get(oldItemPosition).Category.getFullName().equals(newCategories.get(newItemPosition).Category.getFullName());
            }

            @Nullable
            @Override
            public Object getChangePayload(int oldItemPosition, int newItemPosition) {
                //you can return particular field for changed item.
                return super.getChangePayload(oldItemPosition, newItemPosition);
            }

        }
    }
}
