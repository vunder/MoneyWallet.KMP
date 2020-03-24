package ru.alexeystarchikov.moneywallet.Dialogs;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.DialogFragment;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.sqlite.db.SimpleSQLiteQuery;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxSearchView;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.CategoryHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

import static androidx.core.content.ContextCompat.getColor;
import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class CategorySelectionDialogFragment extends DialogFragment {

    private static final String ARG_CATEGORY_ID = CategorySelectionDialogFragment.class.getName() + ".CATEGORY_ID";
    private static final String ARG_ACCOUNT_ID = CategorySelectionDialogFragment.class.getName() + ".ACCOUNT_ID";
    private static final String ARG_SHOW_ACCOUNTS = CategorySelectionDialogFragment.class.getName() + ".SHOW_ACCOUNTS";
    private static final int MAX_PARENT_LEVEL = 128;

    private CategorySelectionDialogFragment.CategorySelectionDialogListener categorySelectionDialogListener;
    private RecyclerView recyclerView;
    private CategorySelectionDialogFragment.CategoryAdapter adapter;

    @Inject
    MoneyWalletDatabase database;

    public interface CategorySelectionDialogListener {
        void onCategorySelected(Category category);

        void onAccountSelected(Account account);
    }

    public void setOnCategorySelectionDialogListener(CategorySelectionDialogFragment.CategorySelectionDialogListener listener) {
        categorySelectionDialogListener = listener;
    }

    public CategorySelectionDialogFragment() {
    }

    public static CategorySelectionDialogFragment newInstance(@Nullable Integer categoryId) {
        return newInstance(categoryId, null, false);
    }

    public static CategorySelectionDialogFragment newInstance(@Nullable Category category,
                                                              @Nullable Account account,
                                                              boolean showAccounts) {
        return newInstance(
                category != null ? category.getId() : null,
                account != null ? account.getId() : null,
                showAccounts
        );
    }

    public static CategorySelectionDialogFragment newInstance(@Nullable Integer categoryId,
                                                              @Nullable Integer accountId,
                                                              boolean showAccounts) {
        CategorySelectionDialogFragment fragment = new CategorySelectionDialogFragment();
        Bundle args = new Bundle();
        if (categoryId != null && categoryId > 0) {
            args.putInt(ARG_CATEGORY_ID, categoryId);
        } else if (accountId != null && accountId > 0) {
            args.putInt(ARG_ACCOUNT_ID, accountId);
        }
        args.putBoolean(ARG_SHOW_ACCOUNTS, showAccounts);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
    }

    @NonNull
    @Override
    @SuppressLint("InflateParams")
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        LayoutInflater inflater = LayoutInflater.from(getContext());
        View view = inflater.inflate(R.layout.dialog_category_selection, null, false);
        setupDialog(view, savedInstanceState != null ? savedInstanceState : getArguments());

        return new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .create();
    }

    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();

    private void setupDialog(View dialogView, Bundle bundle) {
        recyclerView = dialogView.findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new CategorySelectionDialogFragment.CategoryAdapter();
        recyclerView.setAdapter(adapter);
        if (getContext() != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            database
                    .getCategoryDao()
                    .getAll()
                    .observe(this, categories -> {
                        adapter.setCategories(categories, getFrequentCategories(), "");
                        if (categories != null) {
                            int categoryId = 0;
                            if (bundle.containsKey(ARG_CATEGORY_ID)) {
                                categoryId = bundle.getInt(ARG_CATEGORY_ID);
                            } else if (!bundle.containsKey(ARG_ACCOUNT_ID) && preferences.contains("last_used_category_id")) {
                                categoryId = preferences.getInt("last_used_category_id", 0);
                            }
                            if (categoryId > 0) {
                                for (int i = 0; i < categories.size(); ++i) {
                                    if (categories.get(i).getId() == categoryId) {
                                        recyclerView.scrollToPosition(i);
                                        break;
                                    }
                                }
                            }
                            if (bundle.getBoolean(ARG_SHOW_ACCOUNTS, false)) {
                                int finalCategoryId = categoryId;
                                database
                                        .getAccountDao()
                                        .getAll()
                                        .observe(this, accounts -> {
                                            if (accounts != null) {
                                                PreferencesHelper.reorderAccountList(accounts, getContext());
                                                adapter.setAccounts(accounts, database.getCurrencyDao().getAll());
                                                if (finalCategoryId == 0) {
                                                    int accountId = 0;
                                                    if (bundle.containsKey(ARG_ACCOUNT_ID)) {
                                                        accountId = bundle.getInt(ARG_ACCOUNT_ID);
                                                    } else if (preferences.contains("last_used_transfer_account_id")) {
                                                        accountId = preferences.getInt("last_used_transfer_account_id", 0);
                                                    }
                                                    if (accountId > 0) {
                                                        for (int i = 0; i < accounts.size(); ++i) {
                                                            if (accounts.get(i).getId() == accountId) {
                                                                recyclerView.scrollToPosition(categories.size() + i);
                                                                break;
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        });
                            }
                        }
                    });
            SearchView searchView = dialogView.findViewById(R.id.search_view);
            mCompositeDisposable.add(RxSearchView.queryTextChangeEvents(searchView)
                    .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                    .distinctUntilChanged()
                    .subscribeOn(Schedulers.io())
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(this::queryCategories));
            if (preferences.getBoolean("activate_category_search", false)) {
                searchView.setIconified(false);
            }
        }
        Toolbar toolbar = dialogView.findViewById(R.id.toolbar);
        toolbar.inflateMenu(R.menu.menu_category_selection);
        MenuItem addMenuItem = toolbar.getMenu().findItem(R.id.category_add);
        addMenuItem.setOnMenuItemClickListener(menuItem -> {
            mCompositeDisposable.add(CategoryDialogFragment.edit(getParentFragmentManager(), 0).subscribe(category -> {
                if (category != null) {
                    setSelectedCategory(category);
                }
            }));
            return true;
        });
    }

    @Override
    public void onDestroyView() {
        mCompositeDisposable.dispose();

        super.onDestroyView();
    }

    private void queryCategories(String searchText) {
        if (getContext() != null) {
            database
                    .getCategoryDao()
                    .getAll()
                    .observe(this, categories -> {
                        adapter.setCategories(categories, getFrequentCategories(), searchText);
                        if (getArguments() != null && getArguments().getBoolean(ARG_SHOW_ACCOUNTS, false)) {
                            database
                                    .getAccountDao()
                                    .getAll()
                                    .observe(this, accounts -> {
                                        if (accounts != null) {
                                            PreferencesHelper.reorderAccountList(accounts, getContext());
                                            int i = 0;
                                            String text = searchText.toLowerCase();
                                            while (i < accounts.size()) {
                                                if (!accounts.get(i).getName().toLowerCase().contains(text)) {
                                                    accounts.remove(i);
                                                } else {
                                                    ++i;
                                                }
                                            }
                                            adapter.setAccounts(accounts, database.getCurrencyDao().getAll());
                                        }
                                    });
                        }
                    });
        }
    }

    private List<Category> getFrequentCategories() {
        String query = "SELECT Category.* FROM " +
                "(" +
                "SELECT category, SUM(count) AS count FROM " +
                "(" +
                "SELECT CategoryCategoryID AS category, COUNT() AS count FROM `Transaction` WHERE (Date > ?) AND (NOT category IS NULL) GROUP BY category " +
                "UNION ALL " +
                "SELECT Split.CategoryCategoryID AS category, COUNT() AS count FROM Split INNER JOIN `Transaction` ON (`Transaction`.TransactionID=Split.ParentTransactionTransactionID) AND (`Transaction`.Date > ?) WHERE (NOT category IS NULL) GROUP BY category " +
                ") " +
                "GROUP BY category " +
                "ORDER BY count DESC " +
                ") " +
                "INNER JOIN Category ON Category.CategoryID=category " +
                "LIMIT 5 ";
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.add(Calendar.DATE, -90);
        return database.getCategoryDao().query(new SimpleSQLiteQuery(query, new Object[]{DateTypeConverter.toString(calendar.getTime())}));
    }

    private void setSelectedCategory(Category category) {
        if (category != null && getContext() != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            preferences.edit()
                    .putInt("last_used_category_id", category.getId())
                    .remove("last_used_transfer_account_id")
                    .apply();
        }
        if (categorySelectionDialogListener != null) {
            categorySelectionDialogListener.onCategorySelected(category);
            dismiss();
        }
    }

    private void setSelectedAccount(Account account) {
        if (account != null && getContext() != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            preferences.edit()
                    .remove("last_used_category_id")
                    .putInt("last_used_transfer_account_id", account.getId())
                    .apply();
        }
        if (categorySelectionDialogListener != null) {
            categorySelectionDialogListener.onAccountSelected(account);
            dismiss();
        }
    }

    private class CategoryHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private TextView mNameTextView;
        private TextView mTypeTextView;
        private Category mCategory;
        private float nameRegular;
        private float nameBold;
        private float typeRegular;
        private float typeBold;

        private CategoryHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_simple_category, parent, false));

            itemView.setOnClickListener(this);
            mNameTextView = itemView.findViewById(R.id.category_name);
            mTypeTextView = itemView.findViewById(R.id.category_type);

            nameRegular = mNameTextView.getTextSize() / getResources().getDisplayMetrics().density;
            nameBold = mNameTextView.getTextSize() / getResources().getDisplayMetrics().density * 1.2f;
            typeRegular = mTypeTextView.getTextSize() / getResources().getDisplayMetrics().density;
            typeBold = mTypeTextView.getTextSize() / getResources().getDisplayMetrics().density * 1.2f;
        }

        public void bind(Category category, int level, boolean highlight) {
            itemView.setActivated(highlight);
            mCategory = category;
            mNameTextView.setText(String.format("%s%s", new String(new char[level * 5]).replace('\0', ' '), mCategory.getName()));
            if (getContext() != null) {
                if (mCategory.isIncome()) {
                    mTypeTextView.setText(R.string.category_type_income_short);
                    mTypeTextView.setTextColor(getColor(getContext(), android.R.color.holo_green_dark));
                } else {
                    mTypeTextView.setText(R.string.category_type_expense_short);
                    mTypeTextView.setTextColor(getColor(getContext(), android.R.color.holo_red_light));
                }
            }
            mNameTextView.setTextSize(highlight ? nameBold : nameRegular);
            mNameTextView.setTypeface(highlight ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            mTypeTextView.setTextSize(highlight ? typeBold : typeRegular);
            mTypeTextView.setTypeface(highlight ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }

        @Override
        public void onClick(View view) {
            setSelectedCategory(mCategory);
        }

    }

    private class AccountHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private TextView mNameTextView;
        private TextView mBalanceTextView;
        private Account mAccount;

        private AccountHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_simple_account, parent, false));

            itemView.setOnClickListener(this);
            mNameTextView = itemView.findViewById(R.id.account_simple_name);
            mBalanceTextView = itemView.findViewById(R.id.account_simple_balance);
        }

        public void bind(Account account, Currency currency) {
            mAccount = account;
            mNameTextView.setText(String.format(getString(R.string.category_transfer), mAccount.getName()));
            if (getContext() != null) {
                if (mAccount.getBalance() == null) {
                    mAccount.setBalance(BigDecimal.valueOf(
                            database.getAccountDao().getBalance(mAccount.getId())
                    ));
                    database.getAccountDao().update(mAccount);
                }
                mBalanceTextView.setText(currency.amountToText(mAccount.getBalance()));
                if (mAccount.getBalance().compareTo(BigDecimal.ZERO) < 0) {
                    mBalanceTextView.setTextColor(getColor(getContext(), R.color.accountNegativeBalance));
                } else {
                    mBalanceTextView.setTextColor(getColor(getContext(), R.color.accountPositiveBalance));
                }
            }
        }

        @Override
        public void onClick(View view) {
            setSelectedAccount(mAccount);
        }

    }

    static class CategoryItem {
        public Category Category;
        List<Category> Subcategories;
        int Level;
        public Account Account;
        public Currency Currency;
        boolean highlight;

        private CategoryItem(Category category, int level, List<Category> subs) {
            this(category, level, subs, null, null);
        }

        private CategoryItem(Account account, Currency currency) {
            this(null, 0, null, account, currency);
        }

        private CategoryItem(Category category, int level, List<Category> subs, Account account, Currency currency) {
            this.Category = category;
            this.Subcategories = subs;
            this.Level = level;
            this.Account = account;
            this.Currency = currency;
        }
    }

    private class CategoryAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

        private ArrayList<CategoryItem> mCategories = new ArrayList<>();

        private CategoryAdapter() {
        }

        @Override
        public int getItemCount() {
            return mCategories.size();
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            CategoryItem category = mCategories.get(position);
            if (category.Category != null) {
                ((CategorySelectionDialogFragment.CategoryHolder) holder).bind(category.Category, category.Level, category.highlight);
            } else if (category.Account != null) {
                ((CategorySelectionDialogFragment.AccountHolder) holder).bind(category.Account, category.Currency);
            }
        }

        @Override
        public int getItemViewType(int position) {
            return mCategories.get(position).Account != null ? 1 : 0;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            if (viewType == 1)
                return new CategorySelectionDialogFragment.AccountHolder(layoutInflater, parent);
            return new CategorySelectionDialogFragment.CategoryHolder(layoutInflater, parent);
        }

        private void setCategories(List<Category> categories, List<Category> topCategories, String filter) {
            while (mCategories.size() > 0 && mCategories.get(0).Category != null) {
                mCategories.remove(0);
            }
            Collections.sort(categories, (c1, c2) -> {
                int i1 = c1.isIncome() ? 0 : 1;
                int i2 = c2.isIncome() ? 0 : 1;
                String s1 = !StringUtils.isEmpty(c1.getFullName()) ? c1.getFullName() : CategoryHelper.getFullName(c1, categories);
                String s2 = !StringUtils.isEmpty(c2.getFullName()) ? c2.getFullName() : CategoryHelper.getFullName(c2, categories);
                return (i1 - i2) * 1000 + s1.compareTo(s2);
            });
            List<CategoryItem> result = new ArrayList<>();
            for (int i = 0; i < categories.size(); ++i) {
                if (categories.get(i).getParentId() == null) {
                    fillCategories(result, categories.get(i), 0, categories);
                }
            }
            int index = 0;
            if (!filter.isEmpty()) {
                filter = filter.toLowerCase();
            } else {
                for (Category category : topCategories) {
                    CategoryItem categoryItem = new CategoryItem(category, 0, new ArrayList<>());
                    categoryItem.highlight = true;
                    mCategories.add(index++, categoryItem);
                }
            }
            for (int i = 0; i < result.size(); ++i) {
                boolean has = categoryHasText(result.get(i), filter, result);
                if (has) {
                    mCategories.add(index++, result.get(i));
                }
            }
            notifyDataSetChanged();
        }

        private boolean categoryHasText(CategoryItem item, String filter, List<CategoryItem> allItems) {
            boolean result = hasFilter(filter, item.Category.getName().toLowerCase());
            if (!result) {
                List<Category> subs = item.Subcategories;
                for (int i = 0; i < subs.size(); ++i) {
                    Category subitem = subs.get(i);
                    CategoryItem ci = null;
                    for (int j = 0; j < allItems.size(); ++j) {
                        if (allItems.get(j).Category.getId() == subitem.getId()) {
                            ci = allItems.get(j);
                            break;
                        }
                    }
                    if (ci != null) {
                        result = categoryHasText(ci, filter, allItems);
                    }
                    if (result)
                        break;
                }
            }
            return result;
        }

        private boolean hasFilter(String pattern, String name) {
            String[] filters = pattern.split(" ");
            if (filters.length > 2) {
                for (String filter : filters) {
                    if (name.contains(filter)) {
                        return true;
                    }
                }
            } else if (filters.length > 0) {
                return name.contains(filters[0]);
            }
            return false;
        }

        private void fillCategories(List<CategoryItem> result, Category item, int level, List<Category> categories) {
            if (level > MAX_PARENT_LEVEL) {
                return;
            }
            List<Category> subs = new ArrayList<>();
            result.add(new CategoryItem(item, level, subs));
            for (Category subItem : categories) {
                if (subItem.getParentId() != null && subItem.getParentId().equals(item.getId())) {
                    subs.add(subItem);
                    fillCategories(result, subItem, level + 1, categories);
                }
            }
        }

        private void setAccounts(List<Account> accounts, List<Currency> currencies) {
            while (mCategories.size() > 0 && mCategories.get(mCategories.size() - 1).Account != null) {
                mCategories.remove(mCategories.size() - 1);
            }
            int shift = mCategories.size();
            Dictionary<Integer, Currency> currencyHashtable = new Hashtable<>();
            for (int i = 0; i < accounts.size(); ++i) {
                Currency currency = currencyHashtable.get(accounts.get(i).getCurrencyId());
                if (currency == null) {
                    for (int j = 0; j < currencies.size(); ++j) {
                        if (currencies.get(j).getId() == accounts.get(i).getCurrencyId()) {
                            currency = currencies.get(j);
                            currencyHashtable.put(currency.getId(), currency);
                            break;
                        }
                    }
                }
                mCategories.add(i + shift, new CategoryItem(accounts.get(i), currency));
            }
            notifyDataSetChanged();
        }
    }

}
