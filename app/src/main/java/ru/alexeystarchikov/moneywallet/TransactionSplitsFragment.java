package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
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
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Split;


public class TransactionSplitsFragment extends TransactionFragmentBase {

    public interface TransactionListener {
        void onHasSplits(boolean hasSplits);
    }

    private TransactionListener mTransactionListener;
    private SplitsAdapter mSplitsAdapter;

    public void setTransactionListener(TransactionListener listener) {
        mTransactionListener = listener;
    }

    public static TransactionSplitsFragment newInstance(int transactionId) {
        TransactionSplitsFragment fragment = new TransactionSplitsFragment();
        Bundle args = new Bundle();
        args.putInt(TransactionFragment.ARG_TRANSACTION_ID, transactionId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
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
                    Toast.makeText(getContext(), "add split", Toast.LENGTH_SHORT).show();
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
        mSplitsAdapter = new SplitsAdapter();
        recyclerView.setAdapter(mSplitsAdapter);

        return view;
    }

    @Override
    public void saveTransaction() {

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

        public SplitsAdapter() {
            mSplits = new ArrayList<>();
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
