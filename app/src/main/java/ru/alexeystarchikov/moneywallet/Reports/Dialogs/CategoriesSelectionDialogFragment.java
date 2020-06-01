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
import android.widget.CompoundButton;
import android.widget.Toast;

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
import androidx.preference.PreferenceManager;
import androidx.recyclerview.selection.ItemDetailsLookup;
import androidx.recyclerview.selection.SelectionTracker;
import androidx.recyclerview.selection.StorageStrategy;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.Maybe;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.IntegerUtils;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.CategoryHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class CategoriesSelectionDialogFragment extends DialogFragment {
    private static final String ARG_TYPE = "CATEGORIES_TYPE";
    private static final String ARG_MAX_COUNT = "CATEGORIES_MAX_COUNT";
    private static final int MAX_PARENT_LEVEL = 128;

    public static Maybe<Object> select(FragmentManager fragmentManager, ReportSettings settings) {
        return select(fragmentManager, settings, null);
    }

    public static Maybe<Object> select(FragmentManager fragmentManager, ReportSettings settings, Integer maxCount) {
        return Maybe.create(s -> {
            CategoriesSelectionDialogFragment dialog = new CategoriesSelectionDialogFragment();
            Bundle args = new Bundle();
            args.putInt(ARG_TYPE, settings.getInt());
            if (maxCount != null && maxCount > 0) {
                args.putInt(ARG_MAX_COUNT, maxCount);
            }
            dialog.setArguments(args);
            dialog.okListener = v -> {
                dialog.saveState();
                s.onSuccess(new Object());
            };
            dialog.cancelListener = v -> s.onComplete();
            dialog.show(fragmentManager, "ReportCategoriesEditDialog" + new Date().getTime());
        });
    }

    private View.OnClickListener okListener;
    private View.OnClickListener cancelListener;

    @Inject
    MoneyWalletDatabase database;
    @Inject
    ViewModelProvider.Factory viewModelFactory;
    private CustomReportViewModel viewModel;
    private boolean includeEmptyCategory;
    private boolean canIncludeEmptyCategory;
    private ReportSettings reportSettings;
    private int maxCount;
    private SelectionTracker<Long> tracker;
    private List<Category> items;
    private Unbinder unbinder;
    private boolean ignoreRecursiveSelection;

    @BindView(R.id.includeEmptyCategory)
    CheckBox includeEmptyCategoryCheckBox;
    @BindView(R.id.recycler_view)
    RecyclerView recyclerView;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            ReportsViewModel reportsViewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(ReportsViewModel.class);
            ReportPresenter presenter = reportsViewModel.getSelectedReport().getValue();
            if (presenter != null) {
                viewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(presenter.ReportType);
                boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getActivity()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
                viewModel.setPresenter(presenter, getActivity(), preserveDecimals);
                includeEmptyCategory = viewModel.getConfiguration().considerEmptyCategory();
            }
        }
        if (getArguments() != null) {
            reportSettings = ReportSettings.fromInt(getArguments().getInt(ARG_TYPE));
            maxCount = getArguments().getInt(ARG_MAX_COUNT, 0);
            canIncludeEmptyCategory = reportSettings == ReportSettings.Categories;
        }
    }

    @NonNull
    @Override
    @SuppressLint("InflateParams")
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_report_category_selection, null);
        unbinder = ButterKnife.bind(this, view);
        setupDialog();

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .setTitle(R.string.report_settings_categories)
                .setNegativeButton(R.string.dialog_cancel, (di, what) -> {
                    if (cancelListener != null)
                        cancelListener.onClick(null);
                })
                .setPositiveButton(R.string.dialog_ok, (di, what) -> {
                    if (okListener != null)
                        okListener.onClick(null);
                });

        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(di -> raiseNoneSelected());

        return dialog;
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @OnCheckedChanged(R.id.includeEmptyCategory)
    void includeEmptyCategoryChecked(boolean checked) {
        includeEmptyCategory = checked;
        raiseNoneSelected();
    }

    @OnClick({R.id.checkAll, R.id.uncheckAll})
    void checkUncheckAll(Button button) {
        if (tracker != null) {
            if (button.getId() == R.id.uncheckAll) {
                tracker.clearSelection();
            } else if (button.getId() == R.id.checkAll) {
                List<Long> ids = new ArrayList<>(items.size());
                ignoreRecursiveSelection = maxCount > 0;
                for (Category category : items) {
                    ids.add((long) category.getId());
                }
                tracker.setItemsSelected(ids, true);
                ignoreRecursiveSelection = false;
            }
        }
        raiseNoneSelected();
    }

    private void raiseNoneSelected() {
        boolean none = (!canIncludeEmptyCategory || !includeEmptyCategory) && (tracker == null || !tracker.hasSelection());
        if (getDialog() != null) {
            Button button = ((AlertDialog) getDialog()).getButton(AlertDialog.BUTTON_POSITIVE);
            if (button != null) {
                button.setEnabled(!none);
            }
        }
    }

    private void setupDialog() {
        includeEmptyCategoryCheckBox.setVisibility(canIncludeEmptyCategory ? View.VISIBLE : View.GONE);
        includeEmptyCategoryCheckBox.setChecked(includeEmptyCategory);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        CategoryAdapter adapter = new CategoryAdapter();
        recyclerView.setAdapter(adapter);

        if (database.getCategoryDao().hasItems()) {
            List<Category> list = null;
            switch (reportSettings) {
                case Categories:
                case SeveralCategories:
                    list = database.getCategoryDao().all();
                    break;
                case IncomeCategories:
                    list = database.getCategoryDao().allIncome();
                    break;
                case ExpenseCategories:
                    list = database.getCategoryDao().allExpense();
                    break;
            }
            if (list != null) {
                items = list;
                adapter.setItems(list);

                tracker = new SelectionTracker.Builder<>(
                        "mySelection",
                        recyclerView,
                        new MyStableIdKeyProvider(recyclerView),
                        new ItemDetailsLookup<Long>() {
                            @Nullable
                            @Override
                            public ItemDetails<Long> getItemDetails(@NonNull MotionEvent e) {
                                View view = recyclerView.findChildViewUnder(e.getX(), e.getY());
                                if (view != null) {
                                    RecyclerView.ViewHolder vh = recyclerView.getChildViewHolder(view);
                                    if (vh != null) {
                                        return new ItemDetailsLookup.ItemDetails<Long>() {
                                            @Override
                                            public int getPosition() {
                                                return vh.getBindingAdapterPosition();
                                            }

                                            @Override
                                            public Long getSelectionKey() {
                                                return vh.getItemId();
                                            }
                                        };
                                    }
                                }
                                return null;
                            }
                        },
                        StorageStrategy.createLongStorage())
                        .withSelectionPredicate(new SelectionTracker.SelectionPredicate<Long>() {
                            @Override
                            public boolean canSetStateForKey(@NonNull Long key, boolean nextState) {
                                if (nextState && maxCount > 0 && tracker.getSelection().size() >= maxCount) {
                                    Toast.makeText(getContext(), "You cannot select more than 5 categories", Toast.LENGTH_LONG).show();
                                }
                                return !nextState || (maxCount <= 0 || tracker.getSelection().size() < maxCount);
                            }

                            @Override
                            public boolean canSetStateAtPosition(int position, boolean nextState) {
                                if (nextState && maxCount > 0 && tracker.getSelection().size() >= maxCount) {
                                    Toast.makeText(getContext(), "You cannot select more than 5 categories", Toast.LENGTH_LONG).show();
                                }
                                return !nextState || (maxCount <= 0 || tracker.getSelection().size() < maxCount);
                            }

                            @Override
                            public boolean canSelectMultiple() {
                                return true;
                            }
                        })
                        .build();
                int[] ids = viewModel.getConfiguration().getCategories();
                if (reportSettings == ReportSettings.SeveralCategories && ids == null) {
                    //Getting top 5 most frequently used categories for Dynamics in Categories report
                    List<Category> topCategories = database.getCategoryDao().getTopFrequentCategories(5);
                    if (!topCategories.isEmpty()) {
                        ids = new int[topCategories.size()];
                        for (int i = 0; i < topCategories.size(); ++i) {
                            ids[i] = topCategories.get(i).getId();
                        }
                    }
                }
                if (ids != null) {
                    for (int id : ids) {
                        tracker.select((long) id);
                    }
                } else {
                    for (int i = 0; i < (maxCount > 0 ? maxCount : list.size()); ++i) {
                        tracker.select((long) list.get(i).getId());
                    }
                }
                tracker.addObserver(new SelectionTracker.SelectionObserver<Long>() {
                    @Override
                    public void onItemStateChanged(@NonNull Long key, boolean selected) {
                        if (ignoreRecursiveSelection)
                            return;

                        ignoreRecursiveSelection = true;

                        List<Long> ids = new ArrayList<>();
                        List<Category> queue = new ArrayList<>();
                        int id = key.intValue();
                        for (Category item : items) {
                            if (item.getId() == id) {
                                queue.add(item);
                                break;
                            }
                        }
                        int selectedCount = tracker.getSelection().size();
                        while (!queue.isEmpty()) {
                            Category category = queue.get(0);
                            queue.remove(0);
                            for (int i = 0; i < items.size(); ++i) {
                                if (selected && maxCount > 0 && selectedCount >= maxCount)
                                    break;
                                if (!IntegerUtils.valueChanged(items.get(i).getParentId(), category.getId())) {
                                    queue.add(items.get(i));
                                    ids.add((long) items.get(i).getId());
                                    ++selectedCount;
                                }
                            }
                            if (selected && maxCount > 0 && selectedCount >= maxCount)
                                break;
                        }
                        if (!ids.isEmpty())
                            tracker.setItemsSelected(ids, selected);

                        ignoreRecursiveSelection = false;
                    }

                    @Override
                    public void onSelectionChanged() {
                        raiseNoneSelected();
                    }
                });
                adapter.setTracker(tracker);
            }
        } else {
            List<Category> list = new ArrayList<>();
            adapter.setItems(list);
        }
        raiseNoneSelected();
    }

    private void saveState() {
        if (tracker != null) {
            if (tracker.getSelection().size() != items.size()) {
                //Selected some categories
                int[] ids_array = new int[tracker.getSelection().size()];
                int i = 0;
                for (long id : tracker.getSelection()) {
                    ids_array[i++] = (int) id;
                }
                if (ids_array.length == 0 && !canIncludeEmptyCategory) {
                    viewModel.getConfiguration().setCategories(null);
                } else {
                    viewModel.getConfiguration().setCategories(ids_array);
                }
            } else {
                //Selected all categories
                viewModel.getConfiguration().setCategories(null);
            }
        }

        if (canIncludeEmptyCategory) {
            viewModel.getConfiguration().setConsiderEmptyCategory(includeEmptyCategory);
        }
    }

    private class CategoryHolder extends RecyclerView.ViewHolder implements CompoundButton.OnCheckedChangeListener {
        private CheckBox mCheckBox;
        private Category category;

        CategoryHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_report_category, parent, false));

            mCheckBox = itemView.findViewById(R.id.checkBox);
            mCheckBox.setOnCheckedChangeListener(this);
        }

        public void bind(Category category, int level, boolean isActivated) {
            this.category = category;
            mCheckBox.setText(String.format("%s%s", new String(new char[level * 5]).replace('\0', ' '), category.getName()));
            mCheckBox.setChecked(isActivated);
        }

        @Override
        public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
            long key = category.getId();
            if (isChecked)
                tracker.select(key);
            else
                tracker.deselect(key);
        }
    }

    private class CategoryAdapter extends RecyclerView.Adapter<CategoryHolder> {
        private List<CategoryItem> mCategories = new ArrayList<>();
        private SelectionTracker<Long> tracker;

        CategoryAdapter() {
            setHasStableIds(true);
        }

        void setTracker(SelectionTracker<Long> tracker) {
            this.tracker = tracker;
        }

        @Override
        public int getItemCount() {
            return mCategories.size();
        }

        @Override
        public void onBindViewHolder(@NonNull CategoryHolder holder, int position) {
            CategoryItem category = mCategories.get(position);

            if (tracker != null) {
                holder.bind(category.Category, category.Level, tracker.isSelected((long) category.Category.getId()));
            }
        }

        @NonNull
        @Override
        public CategoryHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new CategoryHolder(layoutInflater, parent);
        }

        void setItems(List<Category> categories) {
            List<CategoryItem> newItems = new ArrayList<>();
            Collections.sort(categories, (c1, c2) -> {
                int i1 = c1.isIncome() ? 0 : 1;
                int i2 = c2.isIncome() ? 0 : 1;
                String s1 = !StringUtils.isEmpty(c1.getFullName()) ? c1.getFullName() : CategoryHelper.getFullName(c1, categories);
                String s2 = !StringUtils.isEmpty(c2.getFullName()) ? c2.getFullName() : CategoryHelper.getFullName(c2, categories);
                return (i1 - i2) * 1000 + s1.compareTo(s2);
            });
            for (int i = 0; i < categories.size(); ++i) {
                if (categories.get(i).getParentId() == null) {
                    fillCategories(categories.get(i), 0, categories, newItems);
                }
            }

            mCategories = newItems;
            notifyDataSetChanged();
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

        @Override
        public long getItemId(int position) {
            if (position < 0 || position >= this.getItemCount())
                return -1;
            CategoryItem categoryItem = mCategories.get(position);
            return categoryItem != null && categoryItem.Category != null
                    ? categoryItem.Category.getId()
                    : -1;
        }

        public class CategoryItem {
            public Category Category;
            int Level;

            private CategoryItem(Category category, int level) {
                this.Category = category;
                this.Level = level;
            }
        }
    }
}
