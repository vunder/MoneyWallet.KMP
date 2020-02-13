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
import android.widget.TextView;
import android.widget.Toast;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import javax.inject.Inject;

import io.reactivex.Single;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Services.ReceiptInfoService;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel;
import ru.alexeystarchikov.moneywallet.helpers.ReceiptInfo;
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper;


public class TransactionSplitsFragment extends TransactionFragmentBase implements TransactionScan {

    private static final String TAG = TransactionSplitsFragment.class.getName();

    public static TransactionSplitsFragment newInstance(int transactionId, boolean scheduleMode,
                                                        boolean duplicate, String receiptInfo,
                                                        boolean execute) {
        TransactionSplitsFragment fragment = new TransactionSplitsFragment();
        Bundle args = new Bundle();
        args.putInt(TransactionFragment.ARG_TRANSACTION_ID, transactionId);
        args.putBoolean(TransactionFragment.ARG_SCHEDULE_FLAG, scheduleMode);
        args.putBoolean(TransactionFragment.ARG_DUPLICATE, duplicate);
        if (!StringUtils.isEmpty(receiptInfo)) {
            args.putString(TransactionFragment.ARG_RECEIPT_INFO, receiptInfo);
        }
        args.putBoolean(TransactionFragment.ARG_EDIT_AND_EXECUTE, execute);
        fragment.setArguments(args);
        return fragment;
    }

    private int mTransactionId;
    private boolean mScheduleMode;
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

        if (getArguments() != null) {
            if (getArguments().containsKey(TransactionFragment.ARG_TRANSACTION_ID)) {
                mTransactionId = getArguments().getInt(TransactionFragment.ARG_TRANSACTION_ID);
            }
            mScheduleMode = getArguments().getBoolean(TransactionFragment.ARG_SCHEDULE_FLAG, false);
        }
        if (mTransactionId <= 0) {
            if (getArguments() != null &&
                    getArguments().containsKey(TransactionFragment.ARG_RECEIPT_INFO) &&
                    savedInstanceState == null) {
                ReceiptInfoService svc = new ReceiptInfoService();
                ReceiptInfo info = ScannerHelper.parseReceipt(getArguments().getString(TransactionFragment.ARG_RECEIPT_INFO));
                if (info != null) {
                    mCompositeDisposable.add(
                            svc.login().retry(3)
                                    .flatMap(logged -> {
                                        if (logged) {
                                            return svc.checkReceipt(info.fn, info.fd, info.fpd, info.type, info.date, info.amount).retry(3);
                                        }
                                        return Single.never();
                                    })
                                    .flatMap(present -> {
                                        if (present) {
                                            return svc.getReceipt(info.fn, info.fd, info.fpd).retry(3);
                                        }
                                        if (getContext() != null) {
                                            new AlertDialog.Builder(getContext())
                                                    .setTitle(R.string.receipt_not_found_title)
                                                    .setMessage(R.string.receipt_not_found_message)
                                                    .setNeutralButton(R.string.dialog_ok, (dialogInterface, which) -> {
                                                    })
                                                    .show();
                                        }
                                        return Single.never();
                                    })
                                    .subscribeOn(Schedulers.io())
                                    .observeOn(AndroidSchedulers.mainThread())
                                    .subscribe(receipt -> {
//                                                if (receipt != null) {
//                                                    if (preferences.getBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, true)) {
//                                                        List<Split> splits = new ArrayList<>();
//                                                        for (ReceiptInfoService.ReceiptItem item : receipt.items) {
//                                                            Split split = new Split();
//                                                            split.setAmount(BigDecimal.valueOf(item.sum));
//                                                            split.setMemo(item.price + " x " + item.quantity + "\r\n" + item.name);
//                                                            splits.add(split);
//                                                            mSplitsToAdd.add(split);
//                                                        }
//                                                        mSplitsAdapter.setSplits(splits);
//                                                        mViewModel.setHasSplits(splits.size() > 0);
//                                                    }
//                                                } else if (getContext() != null) {
//                                                    new AlertDialog.Builder(getContext())
//                                                            .setTitle(R.string.receipt_no_data_title)
//                                                            .setMessage(R.string.receipt_no_data_message)
//                                                            .setNeutralButton(R.string.dialog_ok, (dialogInterface, which) -> {
//                                                            })
//                                                            .show();
//                                                }
                                            },
                                            error -> {
                                                if (getContext() != null) {
                                                    new AlertDialog.Builder(getContext())
                                                            .setTitle(R.string.receipt_error_title)
                                                            .setMessage(R.string.receipt_error_message)
                                                            .setNeutralButton(R.string.dialog_ok, (dialogInterface, which) -> {
                                                            })
                                                            .show();
                                                }
                                            })
                    );
                }
            }
        }
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        //mViewModel.amountText().observe(getViewLifecycleOwner(), amount -> mTransactionAmount = amount);
        mViewModel.accountText().observe(getViewLifecycleOwner(), x -> mSplitsAdapter.setCurrency(mViewModel.getCurrency()));
        mViewModel.splits().observe(getViewLifecycleOwner(), mSplitsAdapter::setSplits);
    }

    @Override
    public void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        View view = inflater.inflate(R.layout.fragment_transaction_splits, container, false);

        if (getContext() != null) {
            RecyclerView recyclerView = view.findViewById(R.id.recycler_view);
            recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
            if (mScheduleMode) {
                mTransactionId = 0;
            }
            mSplitsAdapter = new SplitsAdapter(new ArrayList<>(), mViewModel.getCurrency());
            recyclerView.setAdapter(mSplitsAdapter);
        }

        return view;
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

//        if (!mScheduleMode || mEditAndExecute) {
//            TransactionDao dao = mDatabase.getTransactionDao();
//            //adding splits
//            for (int i = 0; i < mSplitsToAdd.size(); ++i) {
//                mSplitsToAdd.get(i).setTransactionId(transactionId);
//                dao.add(mSplitsToAdd.get(i));
//            }
//            //editing splits
//            for (int i = 0; i < mSplitsToEdit.size(); ++i) {
//                dao.update(mSplitsToEdit.get(i));
//            }
//            //removing splits
//            for (int i = 0; i < mSplitsToRemove.size(); ++i) {
//                dao.remove(mSplitsToRemove.get(i));
//            }
//        } else {
//            ScheduledTransactionDao dao = mDatabase.getScheduledTransactionDao();
//            //adding splits
//            for (int i = 0; i < mSplitsToAdd.size(); ++i) {
//                ScheduledSplit scheduledSplit = new ScheduledSplit();
//                Split split = mSplitsToAdd.get(i);
//                scheduledSplit.setAmount(split.getAmount());
//                scheduledSplit.setCategoryId(split.getCategoryId());
//                scheduledSplit.setProjectId(split.getProjectId());
//                scheduledSplit.setMemo(split.getMemo());
//                scheduledSplit.setTransactionId(transactionId);
//                dao.add(scheduledSplit);
//            }
//            //editing splits
//            for (int i = 0; i < mSplitsToEdit.size(); ++i) {
//                Split split = mSplitsToEdit.get(i);
//                ScheduledSplit scheduledSplit = dao.getSplit(split.getId());
//                scheduledSplit.setAmount(split.getAmount());
//                scheduledSplit.setCategoryId(split.getCategoryId());
//                scheduledSplit.setProjectId(split.getProjectId());
//                scheduledSplit.setMemo(split.getMemo());
//                dao.update(scheduledSplit);
//            }
//            //removing splits
//            for (int i = 0; i < mSplitsToRemove.size(); ++i) {
//                dao.removeSplit(mSplitsToRemove.get(i).getId());
//            }
//        }

        return transactionId;
    }

    @Override
    public void scan(ReceiptInfo receiptInfo) {
        if (getContext() == null) {
            return;
        }

        mViewModel.resetSplits();

        ReceiptInfoService svc = new ReceiptInfoService();
        mCompositeDisposable.add(
                svc.login().retry(3)
                        .flatMap(logged -> {
                            if (logged) {
                                return svc.checkReceipt(receiptInfo.fn, receiptInfo.fd, receiptInfo.fpd, receiptInfo.type, receiptInfo.date, receiptInfo.amount).retry(3);
                            }
                            return Single.never();
                        })
                        .flatMap(present -> {
                            if (present) {
                                return svc.getReceipt(receiptInfo.fn, receiptInfo.fd, receiptInfo.fpd).retry(3);
                            }
                            new AlertDialog.Builder(getContext())
                                    .setTitle(R.string.receipt_not_found_title)
                                    .setMessage(R.string.receipt_not_found_message)
                                    .setNeutralButton(R.string.dialog_ok, (dialogInterface, which) -> {
                                    })
                                    .show();
                            return Single.never();
                        })
                        .subscribeOn(Schedulers.io())
                        .observeOn(AndroidSchedulers.mainThread())
                        .subscribe(receipt -> {
//                                    if (receipt != null) {
//                                        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
//                                        if (preferences.getBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, true)) {
//                                            List<Split> splits = new ArrayList<>();
//                                            for (ReceiptInfoService.ReceiptItem item : receipt.items) {
//                                                Split split = new Split();
//                                                split.setAmount(BigDecimal.valueOf(item.sum));
//                                                split.setMemo(item.price + " x " + item.quantity + "\r\n" + item.name);
//                                                splits.add(split);
//                                                mSplitsToAdd.add(split);
//                                            }
//                                            mSplitsAdapter.setSplits(splits);
//                                            mViewModel.setHasSplits(splits.size() > 0);
//                                        }
//                                    } else {
//                                        new AlertDialog.Builder(getContext())
//                                                .setTitle(R.string.receipt_no_data_title)
//                                                .setMessage(R.string.receipt_no_data_message)
//                                                .setNeutralButton(R.string.dialog_ok, (dialogInterface, which) -> {
//                                                })
//                                                .show();
//                                    }
                                },
                                error -> new AlertDialog.Builder(getContext())
                                        .setTitle(R.string.receipt_error_title)
                                        .setMessage(R.string.receipt_error_message)
                                        .setNeutralButton(R.string.dialog_ok, (dialogInterface, which) -> {
                                        })
                                        .show())
        );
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
