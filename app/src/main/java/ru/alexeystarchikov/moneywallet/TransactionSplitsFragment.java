package ru.alexeystarchikov.moneywallet;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.support.annotation.Nullable;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.util.Log;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.TransactionDao;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Split;


public class TransactionSplitsFragment extends TransactionFragmentBase {

    private static final String TAG = TransactionSplitsFragment.class.getName();

    public static TransactionSplitsFragment newInstance(int transactionId) {
        TransactionSplitsFragment fragment = new TransactionSplitsFragment();
        Bundle args = new Bundle();
        args.putInt(TransactionFragment.ARG_TRANSACTION_ID, transactionId);
        fragment.setArguments(args);
        return fragment;
    }

    private static final String FIELD_SPLITS = "SPLITS";
    private static final String FIELD_SPLITS_TO_ADD = "SPLITS_TO_ADD";
    private static final String FIELD_SPLITS_TO_EDIT = "SPLITS_TO_EDIT";
    private static final String FIELD_SPLITS_TO_REMOVE = "SPLITS_TO_REMOVE";

    public interface TransactionListener {
        void onHasSplits(boolean hasSplits);
    }

    private int mTransactionId;
    private int mAccountId;
    private TransactionListener mTransactionListener;
    private SplitsAdapter mSplitsAdapter;
    private List<Split> mSplitsToAdd = new ArrayList<>();
    private List<Split> mSplitsToEdit = new ArrayList<>();
    private List<Split> mSplitsToRemove = new ArrayList<>();

    public void setTransactionListener(TransactionListener listener) {
        mTransactionListener = listener;
    }

    private void raiseHasSplits(boolean hasSplits) {
        if (mTransactionListener != null) {
            mTransactionListener.onHasSplits(hasSplits);
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null && getArguments().containsKey(TransactionFragment.ARG_TRANSACTION_ID)) {
            mTransactionId = getArguments().getInt(TransactionFragment.ARG_TRANSACTION_ID);
        }
        if (mTransactionId > 0) {
            mAccountId = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getTransactionDao()
                    .get(mTransactionId)
                    .getAccountId();
        } else {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext().getApplicationContext());
            if (preferences.contains("last_used_account_id")) {
                //last used account
                mAccountId = preferences.getInt("last_used_account_id", 0);
            }
            if (mAccountId <= 0) {
                mAccountId = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getAccountDao()
                        .all()
                        .get(0)
                        .getId();
            }
        }
        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey(FIELD_SPLITS_TO_ADD)) {
                for (int i = 0; i < savedInstanceState.getInt(FIELD_SPLITS_TO_ADD); ++i) {
                    mSplitsToAdd.add(savedInstanceState.getParcelable(FIELD_SPLITS_TO_ADD + i));
                }
            }
            if (savedInstanceState.containsKey(FIELD_SPLITS_TO_EDIT)) {
                for (int i = 0; i < savedInstanceState.getInt(FIELD_SPLITS_TO_EDIT); ++i) {
                    mSplitsToEdit.add(savedInstanceState.getParcelable(FIELD_SPLITS_TO_EDIT + i));
                }
            }
            if (savedInstanceState.containsKey(FIELD_SPLITS_TO_REMOVE)) {
                for (int i = 0; i < savedInstanceState.getInt(FIELD_SPLITS_TO_REMOVE); ++i) {
                    mSplitsToRemove.add(savedInstanceState.getParcelable(FIELD_SPLITS_TO_REMOVE + i));
                }
            }
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        View view = inflater.inflate(R.layout.fragment_transaction_splits, container, false);

        RecyclerView recyclerView = view.findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));
        List<Split> splits = null;
        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey(FIELD_SPLITS)) {
                for (int i = 0; i < savedInstanceState.getInt(FIELD_SPLITS); ++i) {
                    splits.add(savedInstanceState.getParcelable(FIELD_SPLITS + i));
                }
            }
        }
        if (splits == null) {
            if (mTransactionId > 0) {
                splits = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getTransactionDao()
                        .getSplits(mTransactionId);
            } else {
                splits = new ArrayList<>();
            }
        }
        mSplitsAdapter = new SplitsAdapter(splits, mAccountId);
        recyclerView.setAdapter(mSplitsAdapter);

        return view;
    }

    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_transaction_splits, menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_split_add) {
            SplitEditDialogFragment fragment = SplitEditDialogFragment.newInstance(null,
                    MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                            .getCurrencyDao()
                            .getForAccount(mAccountId)
                            .getId()
            );
            fragment.setDialogListener(split -> {
                mSplitsAdapter.addSplit(split);
                mSplitsToAdd.add(split);
                if (mSplitsAdapter.getItemCount() == 1) {
                    raiseHasSplits(true);
                }
            });
            fragment.show(getChildFragmentManager(), "AddSplit");
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);

        if (mSplitsAdapter.getItemCount() > 0) {
            outState.putInt(FIELD_SPLITS, mSplitsAdapter.getItemCount());
            for (int i = 0; i < mSplitsAdapter.getItemCount(); ++i) {
                outState.putParcelable(FIELD_SPLITS + i, mSplitsAdapter.getSplits().get(i));
            }
        }
        if (mSplitsToAdd.size() > 0) {
            outState.putInt(FIELD_SPLITS_TO_ADD, mSplitsToAdd.size());
            for (int i = 0; i < mSplitsToAdd.size(); ++i) {
                outState.putParcelable(FIELD_SPLITS_TO_ADD + i, mSplitsToAdd.get(i));
            }
        }
        if (mSplitsToEdit.size() > 0) {
            outState.putInt(FIELD_SPLITS_TO_EDIT, mSplitsToEdit.size());
            for (int i = 0; i < mSplitsToEdit.size(); ++i) {
                outState.putParcelable(FIELD_SPLITS_TO_EDIT + i, mSplitsToEdit.get(i));
            }
        }
        if (mSplitsToRemove.size() > 0) {
            outState.putInt(FIELD_SPLITS_TO_REMOVE, mSplitsToRemove.size());
            for (int i = 0; i < mSplitsToRemove.size(); ++i) {
                outState.putParcelable(FIELD_SPLITS_TO_REMOVE + i, mSplitsToRemove.get(i));
            }
        }
    }

    public void resetSplits() {
        mSplitsToAdd.clear();
        mSplitsToRemove.addAll(mSplitsToEdit);
        mSplitsToEdit.clear();
        mSplitsAdapter.resetSplits();
        raiseHasSplits(false);
    }

    @Override
    public boolean canSave() {
        return true;
    }

    @Override
    public int saveTransaction(int transactionId) {
        TransactionDao dao = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getTransactionDao();
        //adding splits
        for (int i = 0; i < mSplitsToAdd.size(); ++i) {
            mSplitsToAdd.get(i).setTransactionId(transactionId);
            dao.add(mSplitsToAdd.get(i));
        }
        //editing splits
        for (int i = 0; i < mSplitsToEdit.size(); ++i) {
            dao.update(mSplitsToEdit.get(i));
        }
        //removing splits
        for (int i = 0; i < mSplitsToRemove.size(); ++i) {
            dao.remove(mSplitsToRemove.get(i));
        }
        return transactionId;
    }

    private void editSplit(Split split) {
        Currency currency = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getCurrencyDao()
                .getForAccount(mAccountId);
        SplitEditDialogFragment fragment = SplitEditDialogFragment.newInstance(split, currency.getId());
        fragment.setDialogListener(s -> {
            split.setCategoryId(s.getCategoryId());
            split.setProjectId(s.getProjectId());
            split.setAmount(s.getAmount());
            split.setMemo(s.getMemo());
            mSplitsAdapter.notifyItemChanged(mSplitsAdapter.mSplits.indexOf(split));
            if (split.getId() > 0) {
                boolean found = false;
                for (int i = 0; i < mSplitsToEdit.size(); ++i) {
                    if (split.getId() == mSplitsToEdit.get(i).getId()) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    mSplitsToEdit.add(s);
                }
            }
        });
        fragment.show(getChildFragmentManager(), "EditSplit");
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        int position = -1;
        try {
            position = mSplitsAdapter.getPosition();
        } catch (Exception e) {
            Log.d(TAG, e.getLocalizedMessage(), e);
            return super.onContextItemSelected(item);
        }
        Split split = mSplitsAdapter.mSplits.get(position);
        switch (item.getItemId()) {
            case R.id.split_item_menu_edit:
                editSplit(split);
                return true;
            case R.id.split_item_menu_delete:
                if (split.getId() == 0) {
                    //Deleting added split
                    for (int i = 0; i < mSplitsToAdd.size(); ++ i) {
                        Split s = mSplitsToAdd.get(i);
                        if ((s.getCategoryId() != null && split.getCategoryId() != null && s.getCategoryId().equals(split.getCategoryId())) &&
                                (s.getProjectId() != null && split.getProjectId() != null && s.getProjectId().equals(split.getProjectId())) &&
                                mSplitsToAdd.get(i).getAmount().compareTo(split.getAmount()) == 0 &&
                                (s.getMemo() != null && split.getMemo() != null && s.getMemo().equals(split.getMemo()))) {
                            mSplitsToAdd.remove(i);
                            break;
                        }
                    }
                } else {
                    //Deleting existing split. Trying to find it in "edit-list"
                    for (int i = 0; i < mSplitsToEdit.size(); ++ i) {
                        if (mSplitsToEdit.get(i).getId() == split.getId()) {
                            mSplitsToEdit.remove(i);
                            mSplitsToRemove.add(split);
                            break;
                        }
                    }
                }
                mSplitsAdapter.removeSplit(split);
                if (mSplitsAdapter.getItemCount() == 0) {
                    raiseHasSplits(false);
                }
                return true;
        }
        return super.onContextItemSelected(item);
    }

    private class SplitsAdapter extends RecyclerView.Adapter<SplitViewHolder> {

        private List<Split> mSplits;
        private Currency mCurrency;
        private Dictionary<Integer, String> mCategories = new Hashtable<>();
        private Dictionary<Integer, String> mProjects = new Hashtable<>();
        private int mPosition;

        public int getPosition() {
            return mPosition;
        }

        public void setPosition(int value) {
            mPosition = value;
        }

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

        public SplitsAdapter(List<Split> splits, int accountId) {
            mSplits = splits;
            mCurrency = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getCurrencyDao()
                    .getForAccount(accountId);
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
            holder.itemView.setOnLongClickListener(v -> {
                setPosition(position);
                return false;
            });
        }

        @Override
        public SplitViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getActivity());
            return new SplitViewHolder(layoutInflater, parent);
        }

        public List<Split> getSplits() {
            return mSplits;
        }

        public void addSplit(Split split) {
            mSplits.add(split);
            notifyDataSetChanged();
        }

        public void removeSplit(Split split) {
            mSplits.remove(split);
            notifyDataSetChanged();
        }

        public void resetSplits() {
            mSplits.clear();
            notifyDataSetChanged();
        }

    }

    private class SplitViewHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener, View.OnCreateContextMenuListener {

        private TextView mCategoryView;
        private TextView mProjectView;
        private TextView mAmountView;
        private TextView mMemoView;
        private Split mSplit;
        private Currency mCurrency;

        public SplitViewHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_split, parent, false));

            mCategoryView = itemView.findViewById(R.id.split_category);
            mProjectView = itemView.findViewById(R.id.split_project);
            mAmountView = itemView.findViewById(R.id.split_amount);
            mMemoView = itemView.findViewById(R.id.split_memo);
            itemView.setOnClickListener(this);
            itemView.setOnCreateContextMenuListener(this);
        }

        public void bind(Split split,
                         Currency currency,
                         Dictionary<Integer, String> categories,
                         Dictionary<Integer, String> projects) {
            mSplit = split;
            mCurrency = currency;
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
            mAmountView.setText(mCurrency.amountToText(mSplit.getAmount()));
            if (mSplit.getMemo() != null && mSplit.getMemo().trim().length() > 0) {
                mMemoView.setText(mSplit.getMemo().trim());
                mMemoView.setVisibility(View.VISIBLE);
            } else {
                mMemoView.setVisibility(View.GONE);
            }
        }

        @Override
        public void onClick(View view) {
            if (mSplit == null)
                return;

            editSplit(mSplit);
//            SplitEditDialogFragment fragment = SplitEditDialogFragment.newInstance(mSplit, mCurrency.getId());
//            fragment.setDialogListener(split -> {
//                mSplit.setCategoryId(split.getCategoryId());
//                mSplit.setProjectId(split.getProjectId());
//                mSplit.setAmount(split.getAmount());
//                mSplit.setMemo(split.getMemo());
//                mSplitsAdapter.notifyItemChanged(mSplitsAdapter.mSplits.indexOf(mSplit));
//                if (mSplit.getId() > 0) {
//                    boolean found = false;
//                    for (int i = 0; i < mSplitsToEdit.size(); ++i) {
//                        if (mSplit.getId() == mSplitsToEdit.get(i).getId()) {
//                            found = true;
//                            break;
//                        }
//                    }
//                    if (!found) {
//                        mSplitsToEdit.add(split);
//                    }
//                }
//            });
//            fragment.show(getChildFragmentManager(), "EditSplit");
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            MenuInflater inflater = getActivity().getMenuInflater();
            inflater.inflate(R.menu.context_menu_split_item, contextMenu);
        }

    }

}
