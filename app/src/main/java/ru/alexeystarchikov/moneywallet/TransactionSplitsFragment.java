package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.util.Log;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;

import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel;


public class TransactionSplitsFragment extends TransactionFragmentBase {

    private static final String TAG = TransactionSplitsFragment.class.getName();

    public static TransactionSplitsFragment newInstance() {
        return new TransactionSplitsFragment();
    }

    private SplitsAdapter mSplitsAdapter;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();

    @Inject
    ViewModelProvider.Factory mViewModelFactory;

    private TransactionEditViewModel mViewModel;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            mViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory).get(TransactionEditViewModel.class);
        }
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mViewModel.accountText().observe(getViewLifecycleOwner(), x -> mSplitsAdapter.setCurrency(mViewModel.getCurrency()));
        mViewModel.amountText().observe(getViewLifecycleOwner(), mAmountValueTextView::setText);
        mViewModel.splitsExtra().observe(getViewLifecycleOwner(), mExtraValueTextView::setText);
        mViewModel.splitsSum().observe(getViewLifecycleOwner(), mSumValueTextView::setText);
        mViewModel.splitsHasExtra().observe(getViewLifecycleOwner(), x -> {
            int value = x ? View.VISIBLE : View.GONE;
            mExtraLayout1.setVisibility(value);
            mExtraLayout2.setVisibility(value);
        });
        mViewModel.splitsExceeded().observe(getViewLifecycleOwner(), x -> mExtraHeaderTextView.setText(x ? R.string.splits_above_amount : R.string.splits_not_assigned_amount));
        mViewModel.splits().observe(getViewLifecycleOwner(), mSplitsAdapter::setSplits);
    }

    @Override
    public void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    private Unbinder mUnbinder;
    @BindView(R.id.amount_value)
    TextView mAmountValueTextView;
    @BindView(R.id.extra_header)
    TextView mExtraHeaderTextView;
    @BindView(R.id.extra_value)
    TextView mExtraValueTextView;
    @BindView(R.id.sum_value)
    TextView mSumValueTextView;
    @BindView(R.id.extra_headers_layout)
    LinearLayout mExtraLayout1;
    @BindView(R.id.extra_values_layout)
    LinearLayout mExtraLayout2;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        View view = inflater.inflate(R.layout.fragment_transaction_splits, container, false);
        mUnbinder = ButterKnife.bind(this, view);

        if (getContext() != null) {
            RecyclerView recyclerView = view.findViewById(R.id.recycler_view);
            recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
            mSplitsAdapter = new SplitsAdapter(new ArrayList<>(), mViewModel.getCurrency());
            recyclerView.setAdapter(mSplitsAdapter);
        }

        return view;
    }

    @Override
    public void onDestroyView() {
        mUnbinder.unbind();
        super.onDestroyView();
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_transaction_splits, menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_split_add) {
            SplitEditDialogFragment fragment = SplitEditDialogFragment.newInstance(null, null,
                    mViewModel.getNewSplitAmount(), null, mViewModel.getCurrency().getId());
            fragment.setDialogListener(split -> mViewModel.addSplit(split));
            fragment.show(getChildFragmentManager(), "AddSplit");
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean canSave() {
        BigDecimal amount = mViewModel.getAmount();
        for (Split split : mSplitsAdapter.getSplits()) {
            amount = amount.subtract(split.getAmount());
        }
        if (mSplitsAdapter.getItemCount() > 0 && amount.compareTo(BigDecimal.ZERO) != 0) {
            Toast.makeText(getContext(), R.string.split_sum_not_matches_transaction, Toast.LENGTH_SHORT).show();
        }
        return mSplitsAdapter.getItemCount() == 0 || amount.compareTo(BigDecimal.ZERO) == 0;
    }

    @Override
    public int saveTransaction(int transactionId) {
        if (getContext() == null)
            return transactionId;

        return transactionId;
    }

    private void editSplit(Split split) {
        if (getContext() == null)
            return;

        SplitEditDialogFragment fragment = SplitEditDialogFragment.newInstance(split, mViewModel.getCurrency().getId());
        fragment.setDialogListener(s -> mViewModel.editSplit(split, s));
        fragment.show(getChildFragmentManager(), "EditSplit");
    }

    @Override
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        int position;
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
                mViewModel.deleteSplit(split);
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
            if (getContext() == null)
                return;

            String category = mCategories.get(categoryId);
            if (category == null) {
                category = mDatabase.getCategoryDao().get(categoryId).getFullName();
                mCategories.put(categoryId, category);
            }
        }

        private void processProject(int projectId) {
            if (getContext() == null)
                return;

            String project = mProjects.get(projectId);
            if (project == null) {
                project = mDatabase.getProjectDao().get(projectId).getFullName();
                mProjects.put(projectId, project);
            }
        }

        SplitsAdapter(List<Split> splits, Currency currency) {
            if (getContext() == null)
                return;

            mSplits = splits;
            mCurrency = currency;
        }

        @Override
        public int getItemCount() {
            return mSplits.size();
        }

        @Override
        public void onBindViewHolder(@NonNull SplitViewHolder holder, int position) {
            Split split = mSplits.get(position);
            if (split.getCategoryId() != null) {
                processCategory(split.getCategoryId());
            }
            if (split.getProjectId() != null) {
                processProject(split.getProjectId());
            }
            holder.bind(split, mCurrency, mCategories, mProjects);
            holder.itemView.setOnLongClickListener(v -> {
                setPosition(holder.getAdapterPosition());
                return false;
            });
        }

        @NonNull
        @Override
        public SplitViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new SplitViewHolder(layoutInflater, parent);
        }

        public List<Split> getSplits() {
            return mSplits;
        }

        void setSplits(List<Split> list) {
            DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new SplitDiffCallback(list, mSplits));
            diffResult.dispatchUpdatesTo(this);
            mSplits = list;
            notifyDataSetChanged();
        }

        void setCurrency(Currency currency) {
            mCurrency = currency;
            notifyDataSetChanged();
        }

        private class SplitDiffCallback extends DiffUtil.Callback {

            List<Split> mOldItems;
            List<Split> mNewItems;

            SplitDiffCallback(List<Split> newItems, List<Split> oldItems) {
                this.mNewItems = newItems;
                this.mOldItems = oldItems;
            }

            @Override
            public int getOldListSize() {
                return mOldItems != null ? mOldItems.size() : 0;
            }

            @Override
            public int getNewListSize() {
                return mNewItems != null ? mNewItems.size() : 0;
            }

            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                return mOldItems.get(oldItemPosition).getId() == mNewItems.get(newItemPosition).getId();
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                return mOldItems.get(oldItemPosition).equals(mNewItems.get(newItemPosition));
            }

            @Nullable
            @Override
            public Object getChangePayload(int oldItemPosition, int newItemPosition) {
                //you can return particular field for changed item.
                return super.getChangePayload(oldItemPosition, newItemPosition);
            }

        }
    }

    private class SplitViewHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener, View.OnCreateContextMenuListener {

        private TextView mCategoryView;
        private TextView mProjectView;
        private TextView mAmountView;
        private TextView mMemoView;
        private Split mSplit;

        SplitViewHolder(LayoutInflater inflater, ViewGroup parent) {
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

        @Override
        public void onClick(View view) {
            if (mSplit == null)
                return;

            editSplit(mSplit);
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (getActivity() != null) {
                MenuInflater inflater = getActivity().getMenuInflater();
                inflater.inflate(R.menu.context_menu_split_item, contextMenu);
            }
        }

    }

}
