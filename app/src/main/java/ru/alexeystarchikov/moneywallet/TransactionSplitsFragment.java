package ru.alexeystarchikov.moneywallet;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.service.autofill.FillEventHistory;
import android.support.annotation.Nullable;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.support.v7.widget.Toolbar;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.TransactionDao;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Split;


public class TransactionSplitsFragment extends TransactionFragmentBase {

    public static TransactionSplitsFragment newInstance(int transactionId) {
        TransactionSplitsFragment fragment = new TransactionSplitsFragment();
        Bundle args = new Bundle();
        args.putInt(TransactionFragment.ARG_TRANSACTION_ID, transactionId);
        fragment.setArguments(args);
        return fragment;
    }

    private static final String FIELD_SPLITS_TO_REMOVE = "SPLITS_TO_REMOVE";

    public interface TransactionListener {
        void onHasSplits(boolean hasSplits);
    }

    private int mTransactionId;
    private TransactionListener mTransactionListener;
    private SplitsAdapter mSplitsAdapter;
    private List<Split> mSplitsToRemove = new ArrayList<>();

    public void setTransactionListener(TransactionListener listener) {
        mTransactionListener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null && getArguments().containsKey(TransactionFragment.ARG_TRANSACTION_ID)) {
            mTransactionId = getArguments().getInt(TransactionFragment.ARG_TRANSACTION_ID);
        }
        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey(FIELD_SPLITS_TO_REMOVE)) {
                TransactionDao dao = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getTransactionDao();
                for (int i = 0; i < savedInstanceState.getInt(FIELD_SPLITS_TO_REMOVE); ++i) {
                    mSplitsToRemove.add(dao.getSplit(savedInstanceState.getInt(FIELD_SPLITS_TO_REMOVE + i)));
                }
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_transaction_splits, container, false);

        Toolbar toolbar = view.findViewById(R.id.toolbar);
        toolbar.inflateMenu(R.menu.menu_split);
        toolbar.setOnMenuItemClickListener(menuItem -> {
            switch (menuItem.getItemId()) {
                case R.id.item_add:
                    int accountId = 0;
                    if (mTransactionId > 0) {
                        accountId = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                                .getTransactionDao()
                                .get(mTransactionId)
                                .getAccountId();
                    } else {
                        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext().getApplicationContext());
                        if (preferences.contains("last_used_account_id")) {
                            //last used account
                            accountId = preferences.getInt("last_used_account_id", 0);
                        }
                        if (accountId <= 0) {
                            accountId = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                                            .getAccountDao()
                                            .all()
                                            .get(0)
                                            .getId();
                        }
                    }
                    SplitEditDialogFragment fragment = SplitEditDialogFragment.newInstance(null,
                            MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                                    .getCurrencyDao()
                                    .getForAccount(accountId)
                                    .getId()
                    );
                    fragment.setDialogListener(split -> {

                    });
                    fragment.show(getChildFragmentManager(), "AddSplit");
                    return true;
                case R.id.item_edit:
                    if (menuItem.isEnabled()) {

                    }
                    return true;
                case R.id.item_delete:
                    if (menuItem.isEnabled()) {

                    }
                    return true;
            }
            return false;
        });

        RecyclerView recyclerView = view.findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));
        List<Split> splits = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getTransactionDao()
                .getSplits(mTransactionId);
        for (Split split : mSplitsToRemove) {
            for (int i = 0; i < splits.size(); ++i) {
                if (splits.get(i).getId() == split.getId()) {
                    splits.remove(i);
                    break;
                }
            }
        }
        mSplitsAdapter = new SplitsAdapter(splits);
        recyclerView.setAdapter(mSplitsAdapter);

        return view;
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        if (mSplitsToRemove.size() > 0) {
            outState.putInt(FIELD_SPLITS_TO_REMOVE, mSplitsToRemove.size());
            for (int i = 0; i < mSplitsToRemove.size(); ++i) {
                outState.putInt(FIELD_SPLITS_TO_REMOVE + i, mSplitsToRemove.get(i).getId());
            }
        }
    }

    public void resetSplits() {
        if (mTransactionListener != null) {
            mTransactionListener.onHasSplits(false);
        }
    }

    @Override
    public boolean canSave() {
        return true;
    }

    @Override
    public int saveTransaction(int transactionId) {
        return transactionId;
    }

    private class SplitsAdapter extends RecyclerView.Adapter<SplitViewHolder> {

        private List<Split> mSplits;
        private Currency mCurrency;
        private Dictionary<Integer, String> mCategories = new Hashtable<>();
        private Dictionary<Integer, String> mProjects = new Hashtable<>();

        private void processCategory(int categoryId) {
            String category = mCategories.get(categoryId);
            if (category == null) {
                category = MoneyWalletDatabase
                        .getInstance(getContext().getApplicationContext())
                        .getCategoryDao()
                        .get(categoryId)
                        .getFullName();
                mCategories.put(categoryId, category);
            }
        }

        private void processProject(int projectId) {
            String project = mProjects.get(projectId);
            if (project == null) {
                project = MoneyWalletDatabase
                        .getInstance(getContext().getApplicationContext())
                        .getProjectDao()
                        .get(projectId)
                        .getFullName();
                mProjects.put(projectId, project);
            }
        }

        public SplitsAdapter(List<Split> splits) {
            mSplits = splits;
            mCurrency = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getCurrencyDao()
                    .getMainCurrency();
        }

        @Override
        public int getItemCount() {
            return mSplits.size();
        }

        @Override
        public void onBindViewHolder(SplitViewHolder holder, int position) {
            Split split = mSplits.get(position);
            if (split.getCategoryId() != null) {
                processCategory(split.getCategoryId());
            }
            if (split.getProjectId() != null) {
                processProject(split.getProjectId());
            }
            holder.bind(split, mCurrency, mCategories, mProjects);
        }

        @Override
        public SplitViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getActivity());
            return new SplitViewHolder(layoutInflater, parent);
        }

        public List<Split> getSplits() {
            return mSplits;
        }

    }

    private class SplitViewHolder extends RecyclerView.ViewHolder {

        private TextView mCategoryView;
        private TextView mProjectView;
        private TextView mAmountView;
        private TextView mMemoView;
        private Split mSplit;

        public SplitViewHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_split, parent, false));

            mCategoryView = itemView.findViewById(R.id.split_category);
            mProjectView = itemView.findViewById(R.id.split_project);
            mAmountView = itemView.findViewById(R.id.split_amount);
            mMemoView = itemView.findViewById(R.id.split_memo);
        }

        public void bind(Split split,
                         Currency currency,
                         Dictionary<Integer, String> categories,
                         Dictionary<Integer, String> projects) {
            mSplit = split;
            if (mSplit.getCategoryId() != null) {
                mCategoryView.setText(categories.get(mSplit.getCategoryId()));
            } else {
                mCategoryView.setText(getString(R.string.EmptyText));
            }
            if (mSplit.getProjectId() != null) {
                mProjectView.setText(projects.get(mSplit.getProjectId()));
            } else {
                mProjectView.setText(getString(R.string.EmptyText));
            }
            mAmountView.setText(currency.amountToText(mSplit.getAmount()));
            if (mSplit.getMemo() != null && mSplit.getMemo().trim().length() > 0) {
                mMemoView.setText(mSplit.getMemo().trim());
                mMemoView.setVisibility(View.VISIBLE);
            } else {
                mMemoView.setVisibility(View.GONE);
            }
        }

    }

}
