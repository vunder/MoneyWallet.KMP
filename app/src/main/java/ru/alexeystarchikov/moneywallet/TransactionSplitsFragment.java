package ru.alexeystarchikov.moneywallet;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;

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
import ru.alexeystarchikov.moneywallet.Dao.ScheduledTransactionDao;
import ru.alexeystarchikov.moneywallet.Dao.TransactionDao;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.ScheduledSplit;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Services.ReceiptInfoService;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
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

    private static final String FIELD_SPLITS = "SPLITS";
    private static final String FIELD_SPLITS_TO_ADD = "SPLITS_TO_ADD";
    private static final String FIELD_SPLITS_TO_EDIT = "SPLITS_TO_EDIT";
    private static final String FIELD_SPLITS_TO_REMOVE = "SPLITS_TO_REMOVE";
    private static final String FIELD_TRANSACTION_AMOUNT = "SPLITS_TO_REMOVE";

    public interface TransactionListener {
        void onHasSplits(boolean hasSplits);

        void onChanged();
    }

    private int mTransactionId;
    private boolean mScheduleMode;
    private boolean mEditAndExecute;
    private boolean mDuplicate;
    private int mAccountId;
    private TransactionListener mTransactionListener;
    private SplitsAdapter mSplitsAdapter;
    private List<Split> mSplitsToAdd = new ArrayList<>();
    private List<Split> mSplitsToEdit = new ArrayList<>();
    private List<Split> mSplitsToRemove = new ArrayList<>();
    private BigDecimal mTransactionAmount = BigDecimal.ZERO;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();

    void setTransactionListener(TransactionListener listener) {
        mTransactionListener = listener;
    }

    private void raiseHasSplits(boolean hasSplits) {
        if (mTransactionListener != null) {
            mTransactionListener.onHasSplits(hasSplits);
        }
    }

    private void raiseChanged() {
        if (mTransactionListener != null) {
            mTransactionListener.onChanged();
        }
    }

    public void setSplits(List<Split> splits) {
        if (mSplitsToAdd.isEmpty() && mSplitsToEdit.isEmpty() && mSplitsToRemove.isEmpty() && !mScheduleMode) {
            mSplitsAdapter.getSplits().clear();
            for (Split splitTemplate : splits) {
                Split split = new Split();
                split.setAmount(splitTemplate.getAmount());
                split.setCategoryId(splitTemplate.getCategoryId());
                split.setProjectId(splitTemplate.getProjectId());
                split.setMemo(splitTemplate.getMemo());
                mSplitsToAdd.add(split);
                mSplitsAdapter.getSplits().add(split);
            }
            mSplitsAdapter.notifyDataSetChanged();
        }
    }

    private void setAccount(int accountId) {
        mAccountId = accountId;
        mSplitsAdapter.setAccount(accountId);
    }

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
            mEditAndExecute = getArguments().getBoolean(TransactionFragment.ARG_EDIT_AND_EXECUTE, false);
            mDuplicate = getArguments().getBoolean(TransactionFragment.ARG_DUPLICATE, false);
        }
        if (mTransactionId > 0) {
            if (!mScheduleMode) {
                mAccountId = mDatabase.getTransactionDao().get(mTransactionId).getAccountId();
                mTransactionAmount = mDatabase.getTransactionDao().get(mTransactionId).getAmount();
            } else {
                mAccountId = mDatabase.getScheduledTransactionDao().get(mTransactionId).getAccountId();
                mTransactionAmount = mDatabase.getScheduledTransactionDao().get(mTransactionId).getAmount();
            }
        } else {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            if (getArguments() != null && getArguments().containsKey(TransactionFragment.ARG_ACCOUNT_ID) && savedInstanceState == null) {
                mAccountId = getArguments().getInt(TransactionFragment.ARG_ACCOUNT_ID);
            } else {
                mAccountId = PreferencesHelper.getLastUsedAccountId(preferences, mDatabase);
            }
            if (mAccountId <= 0) {
                List<Account> accounts = mDatabase.getAccountDao().all();
                if (!accounts.isEmpty()) {
                    mAccountId = accounts.get(0).getId();
                }
            }
            if (getArguments() != null && getArguments().containsKey(TransactionFragment.ARG_AMOUNT) && savedInstanceState == null) {
                mTransactionAmount = (BigDecimal) getArguments().getSerializable(TransactionFragment.ARG_AMOUNT);
            }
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
                                                if (receipt != null) {
                                                    if (preferences.getBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, true)) {
                                                        List<Split> splits = new ArrayList<>();
                                                        for (ReceiptInfoService.ReceiptItem item : receipt.items) {
                                                            Split split = new Split();
                                                            split.setAmount(BigDecimal.valueOf(item.sum));
                                                            split.setMemo(item.price + " x " + item.quantity + "\r\n" + item.name);
                                                            splits.add(split);
                                                            mSplitsToAdd.add(split);
                                                        }
                                                        mSplitsAdapter.setSplits(splits);
                                                        raiseHasSplits(splits.size() > 0);
                                                    }
                                                } else if (getContext() != null) {
                                                    new AlertDialog.Builder(getContext())
                                                            .setTitle(R.string.receipt_no_data_title)
                                                            .setMessage(R.string.receipt_no_data_message)
                                                            .setNeutralButton(R.string.dialog_ok, (dialogInterface, which) -> {
                                                            })
                                                            .show();
                                                }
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
        if (savedInstanceState != null) {
            for (int i = 0; i < savedInstanceState.getInt(FIELD_SPLITS_TO_ADD, 0); ++i) {
                mSplitsToAdd.add(savedInstanceState.getParcelable(FIELD_SPLITS_TO_ADD + i));
            }
            for (int i = 0; i < savedInstanceState.getInt(FIELD_SPLITS_TO_EDIT, 0); ++i) {
                mSplitsToEdit.add(savedInstanceState.getParcelable(FIELD_SPLITS_TO_EDIT + i));
            }
            for (int i = 0; i < savedInstanceState.getInt(FIELD_SPLITS_TO_REMOVE, 0); ++i) {
                mSplitsToRemove.add(savedInstanceState.getParcelable(FIELD_SPLITS_TO_REMOVE + i));
            }
            mTransactionAmount = (BigDecimal) savedInstanceState.getSerializable(FIELD_TRANSACTION_AMOUNT);
            if (mTransactionAmount == null) {
                if (mTransactionId > 0) {
                    mTransactionAmount = mDatabase.getTransactionDao().get(mTransactionId).getAmount();
                } else {
                    mTransactionAmount = BigDecimal.ZERO;
                }
            }
        }
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mViewModel.amount().observe(getViewLifecycleOwner(), amount -> mTransactionAmount = amount);
        mViewModel.account().observe(getViewLifecycleOwner(), account -> setAccount(account.getId()));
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
            List<Split> splits = new ArrayList<>();
            if (savedInstanceState != null) {
                if (savedInstanceState.containsKey(FIELD_SPLITS)) {
                    for (int i = 0; i < savedInstanceState.getInt(FIELD_SPLITS); ++i) {
                        splits.add(savedInstanceState.getParcelable(FIELD_SPLITS + i));
                    }
                }
            } else if (mTransactionId > 0) {
                if (!mScheduleMode) {
                    splits = mDatabase.getTransactionDao().getSplits(mTransactionId);
                    if (mDuplicate) {
                        for (Split split : splits) {
                            split.setId(0);
                            split.setTransactionId(0);
                            mSplitsToAdd.add(split);
                        }
                    }
                } else {
                    List<ScheduledSplit> scheduledSplits = mDatabase.getScheduledTransactionDao().getSplits(mTransactionId);
                    ScheduledTransaction scheduledTransaction = mDatabase.getScheduledTransactionDao().get(mTransactionId);
                    for (ScheduledSplit scheduledSplit : scheduledSplits) {
                        Split split = new Split();
                        if (!mEditAndExecute) {
                            split.setId(scheduledSplit.getId());
                            split.setTransactionId(scheduledSplit.getTransactionId());
                        }
                        split.setAmount(scheduledSplit.getAmount());
                        split.setCategoryId(scheduledSplit.getCategoryId());
                        split.setProjectId(scheduledSplit.getProjectId());
                        split.setMemo(MemoTemplatesHelper.processTemplates(getContext(), scheduledSplit.getMemo(), scheduledTransaction.getNextPayDate()));
                        splits.add(split);
                        if (mEditAndExecute) {
                            mSplitsToAdd.add(split);
                        }
                    }
                }
            }
            if (mScheduleMode) {
                mTransactionId = 0;
            }
            mSplitsAdapter = new SplitsAdapter(splits, mAccountId);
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
            SplitEditDialogFragment fragment;
            int currencyId = mDatabase.getCurrencyDao().getForAccount(mAccountId).getId();
            if (mSplitsAdapter.getItemCount() == 0) {
                fragment = SplitEditDialogFragment.newInstance(null, currencyId);
            } else {
                BigDecimal amount = mTransactionAmount;
                for (Split split : mSplitsAdapter.getSplits()) {
                    amount = amount.subtract(split.getAmount());
                }
                fragment = SplitEditDialogFragment.newInstance(null, null,
                        amount, null, currencyId);
            }
            fragment.setDialogListener(split -> {
                raiseChanged();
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
    public void onSaveInstanceState(@NonNull Bundle outState) {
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
        outState.putSerializable(FIELD_TRANSACTION_AMOUNT, mTransactionAmount);
    }

    void resetSplits() {
        mSplitsToAdd.clear();
        mSplitsToRemove.addAll(mSplitsToEdit);
        mSplitsToEdit.clear();
        mSplitsAdapter.resetSplits();
        raiseHasSplits(false);
        raiseChanged();
    }

    @Override
    public boolean canSave() {
        BigDecimal amount = mTransactionAmount;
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

        if (!mScheduleMode || mEditAndExecute) {
            TransactionDao dao = mDatabase.getTransactionDao();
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
        } else {
            ScheduledTransactionDao dao = mDatabase.getScheduledTransactionDao();
            //adding splits
            for (int i = 0; i < mSplitsToAdd.size(); ++i) {
                ScheduledSplit scheduledSplit = new ScheduledSplit();
                Split split = mSplitsToAdd.get(i);
                scheduledSplit.setAmount(split.getAmount());
                scheduledSplit.setCategoryId(split.getCategoryId());
                scheduledSplit.setProjectId(split.getProjectId());
                scheduledSplit.setMemo(split.getMemo());
                scheduledSplit.setTransactionId(transactionId);
                dao.add(scheduledSplit);
            }
            //editing splits
            for (int i = 0; i < mSplitsToEdit.size(); ++i) {
                Split split = mSplitsToEdit.get(i);
                ScheduledSplit scheduledSplit = dao.getSplit(split.getId());
                scheduledSplit.setAmount(split.getAmount());
                scheduledSplit.setCategoryId(split.getCategoryId());
                scheduledSplit.setProjectId(split.getProjectId());
                scheduledSplit.setMemo(split.getMemo());
                dao.update(scheduledSplit);
            }
            //removing splits
            for (int i = 0; i < mSplitsToRemove.size(); ++i) {
                dao.removeSplit(mSplitsToRemove.get(i).getId());
            }
        }

        return transactionId;
    }

    @Override
    public void scan(ReceiptInfo receiptInfo) {
        mSplitsToAdd.clear();
        mSplitsToEdit.clear();
        for (Split split : mSplitsAdapter.getSplits()) {
            if (split.getId() > 0) {
                mSplitsToRemove.add(split);
            }
            mSplitsAdapter.resetSplits();
        }
        raiseHasSplits(false);

        if (getContext() == null) {
            return;
        }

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
                                    if (receipt != null) {
                                        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
                                        if (preferences.getBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, true)) {
                                            List<Split> splits = new ArrayList<>();
                                            for (ReceiptInfoService.ReceiptItem item : receipt.items) {
                                                Split split = new Split();
                                                split.setAmount(BigDecimal.valueOf(item.sum));
                                                split.setMemo(item.price + " x " + item.quantity + "\r\n" + item.name);
                                                splits.add(split);
                                                mSplitsToAdd.add(split);
                                            }
                                            mSplitsAdapter.setSplits(splits);
                                            raiseHasSplits(splits.size() > 0);
                                        }
                                    } else {
                                        new AlertDialog.Builder(getContext())
                                                .setTitle(R.string.receipt_no_data_title)
                                                .setMessage(R.string.receipt_no_data_message)
                                                .setNeutralButton(R.string.dialog_ok, (dialogInterface, which) -> {
                                                })
                                                .show();
                                    }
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

        Currency currency = mDatabase.getCurrencyDao().getForAccount(mAccountId);
        SplitEditDialogFragment fragment = SplitEditDialogFragment.newInstance(split, currency.getId());
        fragment.setDialogListener(s -> {
            raiseChanged();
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
                if (split.getId() == 0) {
                    //Deleting added split
                    for (int i = 0; i < mSplitsToAdd.size(); ++i) {
                        Split s = mSplitsToAdd.get(i);
                        if (!IntegerUtils.valueChanged(s.getCategoryId(), split.getCategoryId()) &&
                                !IntegerUtils.valueChanged(s.getProjectId(), split.getProjectId()) &&
                                mSplitsToAdd.get(i).getAmount().compareTo(split.getAmount()) == 0 &&
                                !StringUtils.textChanged(s.getMemo(), split.getMemo())) {
                            mSplitsToAdd.remove(i);
                            break;
                        }
                    }
                } else {
                    //Deleting existing split. Trying to find it in "edit-list"
                    for (int i = 0; i < mSplitsToEdit.size(); ++i) {
                        if (mSplitsToEdit.get(i).getId() == split.getId()) {
                            mSplitsToEdit.remove(i);
                            break;
                        }
                    }
                    mSplitsToRemove.add(split);
                }
                mSplitsAdapter.removeSplit(split);
                if (mSplitsAdapter.getItemCount() == 0) {
                    raiseHasSplits(false);
                }
                raiseChanged();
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

        SplitsAdapter(List<Split> splits, int accountId) {
            if (getContext() == null)
                return;

            mSplits = splits;
            mCurrency = mDatabase.getCurrencyDao().getForAccount(accountId);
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

        void addSplit(Split split) {
            mSplits.add(split);
            notifyDataSetChanged();
        }

        void removeSplit(Split split) {
            mSplits.remove(split);
            notifyDataSetChanged();
        }

        void resetSplits() {
            mSplits.clear();
            notifyDataSetChanged();
        }

        void setSplits(List<Split> list) {
            mSplits = list;
            notifyDataSetChanged();
        }

        void setAccount(int accountId) {
            mCurrency = mDatabase.getCurrencyDao().getForAccount(accountId);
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
