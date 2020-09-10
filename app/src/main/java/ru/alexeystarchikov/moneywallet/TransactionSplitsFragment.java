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

import java.util.ArrayList;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.Split;


public class TransactionSplitsFragment extends TransactionFragmentBase {

    private static final String TAG = TransactionSplitsFragment.class.getName();

    public static TransactionSplitsFragment newInstance() {
        return new TransactionSplitsFragment();
    }

    private SplitsAdapter mSplitsAdapter;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel.accountText().observe(getViewLifecycleOwner(), x -> mSplitsAdapter.setCurrency(viewModel.getCurrency()));
        viewModel.amountText().observe(getViewLifecycleOwner(), mAmountValueTextView::setText);
        viewModel.splitsExtra().observe(getViewLifecycleOwner(), mExtraValueTextView::setText);
        viewModel.splitsSum().observe(getViewLifecycleOwner(), mSumValueTextView::setText);
        viewModel.splitsHasExtra().observe(getViewLifecycleOwner(), x -> {
            int value = x ? View.VISIBLE : View.GONE;
            mExtraLayout1.setVisibility(value);
            mExtraLayout2.setVisibility(value);
        });
        viewModel.splitsExceeded().observe(getViewLifecycleOwner(), x -> mExtraHeaderTextView.setText(x ? R.string.splits_above_amount : R.string.splits_not_assigned_amount));
        viewModel.splits().observe(getViewLifecycleOwner(), mSplitsAdapter::setSplits);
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
    @BindView(R.id.recycler_view)
    RecyclerView recyclerView;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        View view = inflater.inflate(R.layout.fragment_transaction_splits, container, false);
        mUnbinder = ButterKnife.bind(this, view);

        if (getContext() != null) {
            recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
            mSplitsAdapter = new SplitsAdapter(viewModel.getCurrency());
            recyclerView.setAdapter(mSplitsAdapter);
        }

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        Fragment fragment = getChildFragmentManager().findFragmentByTag("AddSplit");
        if (fragment != null) {
            ((SplitEditDialogFragment) fragment).setDialogListener(viewModel::addSplit);
        } else {
            fragment = getChildFragmentManager().findFragmentByTag("DuplicateSplit");
            if (fragment != null) {
                ((SplitEditDialogFragment) fragment).setDialogListener(viewModel::addSplit);
            } else {
                fragment = getChildFragmentManager().findFragmentByTag("EditSplit");
                if (fragment != null) {
//                    ((SplitEditDialogFragment) fragment).setDialogListener(s -> mViewModel.editSplit(split, s));
                }
            }
        }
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
            SplitEditDialogFragment fragment = SplitEditDialogFragment.Companion.newInstance(null, null,
                    viewModel.getNewSplitAmount(), null, viewModel.getCurrency().getId());
            fragment.setDialogListener(viewModel::addSplit);
            fragment.show(getChildFragmentManager(), "AddSplit");
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void editSplit(Split split) {
        if (getContext() == null)
            return;

        SplitEditDialogFragment fragment = SplitEditDialogFragment.Companion.newInstance(split, viewModel.getCurrency().getId());
        fragment.setDialogListener(s -> viewModel.editSplit(split, s));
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
                viewModel.deleteSplit(split);
                return true;
            case R.id.split_item_menu_duplicate:
                SplitEditDialogFragment fragment = SplitEditDialogFragment.Companion.newInstance(
                        split.getCategoryId(), split.getProjectId(), split.getAmount(),
                        split.getMemo(), viewModel.getCurrency().getId()
                );
                fragment.setDialogListener(viewModel::addSplit);
                fragment.show(getChildFragmentManager(), "DuplicateSplit");
                return true;
        }
        return super.onContextItemSelected(item);
    }

    private class SplitsAdapter extends RecyclerView.Adapter<SplitViewHolder> {

        private List<Split> mSplits = new ArrayList<>();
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
                category = database.getCategoryDao().get(categoryId).getFullName();
                mCategories.put(categoryId, category);
            }
        }

        private void processProject(int projectId) {
            if (getContext() == null)
                return;

            String project = mProjects.get(projectId);
            if (project == null) {
                project = database.getProjectDao().get(projectId).getFullName();
                mProjects.put(projectId, project != null ? project : "");
            }
        }

        SplitsAdapter(Currency currency) {
            if (getContext() == null)
                return;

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
                setPosition(holder.getBindingAdapterPosition());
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
            mSplits = list;
            notifyDataSetChanged();
        }

        void setCurrency(Currency currency) {
            mCurrency = currency;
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
