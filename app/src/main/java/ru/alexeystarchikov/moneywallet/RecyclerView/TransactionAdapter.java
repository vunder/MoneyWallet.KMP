package ru.alexeystarchikov.moneywallet.RecyclerView;

import android.app.Activity;
import android.content.Intent;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.Locale;
import java.util.Objects;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.paging.DataSource;
import androidx.paging.LivePagedListBuilder;
import androidx.paging.PagedList;
import androidx.paging.PagedListAdapter;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.selection.SelectionTracker;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.TransactionDao;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.AccountType;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.TransactionActivity;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

import static androidx.core.content.ContextCompat.getColor;

public class TransactionAdapter extends PagedListAdapter<Transaction, RecyclerView.ViewHolder> {
    private Activity mActivity;
    private MoneyWalletDatabase mDatabase;
    private TransactionDao mTransactionsDao;
    private boolean mCanEditTransactions;
    private boolean mHasContextMenu;
    private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();
    private Dictionary<Integer, String> mAccounts = new Hashtable<>();
    private Dictionary<Integer, String> mReceivers = new Hashtable<>();
    private Dictionary<Integer, String> mCategories = new Hashtable<>();
    private Dictionary<Integer, String> mProjects = new Hashtable<>();
    private boolean showTime;
    private SelectionTracker<Long> tracker;
    private OnIdClickListener clickListener;
    private OnIdClickListener longClickListener;

    private int mPosition;
    public int getPosition() {
        return mPosition;
    }
    public void setPosition(int value) {
        mPosition = value;
    }

    public final LiveData<PagedList<Transaction>> mTransactionsList;

    public TransactionAdapter(Activity activity, MoneyWalletDatabase database,
                              DataSource.Factory<Integer, Transaction> dataSourceFactory,
                              boolean canEditTransactions,
                              boolean hasContextMenu, OnIdClickListener clickListener,
                              OnIdClickListener longClickListener) {
        super(new DiffUtil.ItemCallback<Transaction>() {
            @Override
            public boolean areItemsTheSame(@NonNull Transaction oldUser, @NonNull Transaction newUser) {
                // User properties may have changed if reloaded from the DB, but ID is fixed
                return oldUser.getId() == newUser.getId();
            }

            @Override
            public boolean areContentsTheSame(@NonNull Transaction oldUser, @NonNull Transaction newUser) {
                // NOTE: if you use equals, your object must properly override Object#equals()
                // Incorrectly returning false here will result in too many animations.
                return oldUser.equals(newUser);
            }
        });

        mActivity = activity;
        mDatabase = database;
        mTransactionsDao = database.getTransactionDao();
        mCanEditTransactions = canEditTransactions;
        mHasContextMenu = hasContextMenu;
        this.showTime = PreferenceManager.getDefaultSharedPreferences(activity).getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false);

        PagedList.Config pagedListConfig =
                (new PagedList.Config.Builder())
                        .setEnablePlaceholders(true)
                        .setPrefetchDistance(50)
                        .setPageSize(50)
                        .setInitialLoadSizeHint(20)
                        .build();
        mTransactionsList = new LivePagedListBuilder<>(dataSourceFactory, pagedListConfig).build();

        this.clickListener = clickListener;
        this.longClickListener = longClickListener;
        setHasStableIds(true);
    }

    public void setTracker(SelectionTracker<Long> tracker) {
        this.tracker = tracker;
    }

    private String getString(int id) {
        return mActivity.getString(id);
    }

    private void processCurrencyForAccount(int accountId, MoneyWalletDatabase db) {
        Currency currency = mCurrencies.get(accountId);
        if (currency == null) {
            currency = db.getCurrencyDao().getForAccount(accountId);
            mCurrencies.put(accountId, currency);
        }
    }

    private void processAccount(int accountId, MoneyWalletDatabase db) {
        String accountName = mAccounts.get(accountId);
        if (accountName == null) {
            Account account = db.getAccountDao().get(accountId);
            accountName = account != null ? account.getName() : "[Deleted " + accountId + "]";
            mAccounts.put(accountId, accountName);
        }
    }

    private void processReceiver(int receiverId, MoneyWalletDatabase db) {
        String receiver = mReceivers.get(receiverId);
        if (receiver == null) {
            receiver = db.getReceiverDao().get(receiverId).getName();
            mReceivers.put(receiverId, receiver);
        }
    }

    private void processCategory(int categoryId, MoneyWalletDatabase db) {
        String category = mCategories.get(categoryId);
        if (category == null) {
            category = db.getCategoryDao().get(categoryId).getFullName();
            if (category != null) {
                mCategories.put(categoryId, category);
            }
        }
    }

    private void processProject(int projectId, MoneyWalletDatabase db) {
        String project = mProjects.get(projectId);
        if (project == null) {
            project = db.getProjectDao().get(projectId).getFullName();
            if (project != null) {
                mProjects.put(projectId, project);
            }
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, final int position) {
        Transaction transaction = getItem(position);
        if (transaction == null)
            return;

        Transaction otherTransaction = null;
        boolean hasSplits = false;
        boolean hasLocation = mTransactionsDao.hasLocation(transaction.getId());
        boolean hasImages = mTransactionsDao.hasImages(transaction.getId());
        processCurrencyForAccount(transaction.getAccountId(), mDatabase);
        processAccount(transaction.getAccountId(), mDatabase);
        if (transaction.getOtherTransactionId() != null) {
            otherTransaction = mTransactionsDao.get(transaction.getOtherTransactionId());
            if (otherTransaction != null) {
                processCurrencyForAccount(otherTransaction.getAccountId(), mDatabase);
                processAccount(otherTransaction.getAccountId(), mDatabase);
                if (otherTransaction.getProjectId() != null) {
                    processProject(otherTransaction.getProjectId(), mDatabase);
                }
            }
        } else {
            if (transaction.getReceiverId() != null) {
                processReceiver(transaction.getReceiverId(), mDatabase);
            }
            if (transaction.getCategoryId() != null) {
                processCategory(transaction.getCategoryId(), mDatabase);
            } else {
                hasSplits = mTransactionsDao.hasSplits(transaction.getId());
            }
        }
        if (transaction.getProjectId() != null) {
            processProject(transaction.getProjectId(), mDatabase);
        }
        if (holder instanceof TransactionHolder) {
            ((TransactionHolder) holder).bind(transaction, mCurrencies, mAccounts, mReceivers, mCategories,
                    mProjects, hasSplits, hasLocation, hasImages, tracker != null && tracker.isSelected((long) transaction.getId()));
        } else {
            ((TransferHolder) holder).bind(transaction, otherTransaction, mDatabase, mCurrencies, mAccounts,
                    mProjects, hasLocation, hasImages, tracker != null && tracker.isSelected((long) transaction.getId()));
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater layoutInflater = LayoutInflater.from(mActivity);
        RecyclerView.ViewHolder viewHolder;
        if (viewType == 1) {
            viewHolder = new TransferHolder(layoutInflater, parent, showTime, clickListener, longClickListener);
        } else {
            viewHolder = new TransactionHolder(layoutInflater, parent, showTime, clickListener, longClickListener);
        }
        return viewHolder;
    }

    @Override
    public int getItemViewType(int position) {
        Transaction transaction = getItem(position);
        if (transaction != null && transaction.getOtherTransactionId() != null) {
            return 1;
        }
        return 0;
    }

    @Override
    public long getItemId(int position) {
        return Objects.requireNonNull(Objects.requireNonNull(getCurrentList()).get(position)).getId();
    }

    private class TransactionHolder extends RecyclerView.ViewHolder {
        private Transaction transaction;
        private ImageView selectionImageView;
        private TextView mDateTextView;
        private TextView mTimeTextView;
        private TextView mYearTextView;
        private TextView mNumberTextView;
        private TextView mAmountTextView;
        private TextView mAccountTextView;
        private TextView mReceiverTextView;
        private TextView mCategoryTextView;
        private TextView mProjectTextView;
        private TextView mMemoTextView;
        private ImageView mTypeIcon;
        private ImageView mLocationIcon;
        private ImageView mImagesIcon;
        private ImageView mConfirmIcon;
        private SimpleDateFormat mDateFormat = new SimpleDateFormat("dd.MM", Locale.getDefault());
        private SimpleDateFormat mTimeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
        private boolean mShowTime;

        TransactionHolder(LayoutInflater inflater, ViewGroup parent, boolean showTime,
                          @Nullable OnIdClickListener clickListener,
                          @Nullable OnIdClickListener longClickListener) {
            super(inflater.inflate(R.layout.list_item_transaction, parent, false));

            if (clickListener != null) {
                itemView.setOnClickListener(v -> clickListener.onClick(transaction.getId()));
            }
            if (longClickListener != null) {
                itemView.setOnLongClickListener(v -> {
                    longClickListener.onClick(transaction.getId());
                    return false;
                });
            }

            //mIconTextView = itemView.findViewById(R.id.transaction_icon);
            selectionImageView = itemView.findViewById(R.id.selection_icon);
            mDateTextView = itemView.findViewById(R.id.transaction_date);
            mTimeTextView = itemView.findViewById(R.id.transaction_time);
            mYearTextView = itemView.findViewById(R.id.transaction_date_year);
            mNumberTextView = itemView.findViewById(R.id.transaction_number);
            mAmountTextView = itemView.findViewById(R.id.transaction_amount);
            mAccountTextView = itemView.findViewById(R.id.transaction_account_name_or_balance);
            mReceiverTextView = itemView.findViewById(R.id.transaction_receiver);
            mCategoryTextView = itemView.findViewById(R.id.transaction_category);
            mProjectTextView = itemView.findViewById(R.id.transaction_project);
            mMemoTextView = itemView.findViewById(R.id.transaction_memo);
            mTypeIcon = itemView.findViewById(R.id.transaction_icon_type);
            mLocationIcon = itemView.findViewById(R.id.transaction_icon_location);
            mImagesIcon = itemView.findViewById(R.id.transaction_icon_images);
            mConfirmIcon = itemView.findViewById(R.id.transaction_icon_confirm);
            mShowTime = showTime;
            mTimeTextView.setVisibility(mShowTime ? View.VISIBLE : View.GONE);
        }

        public void bind(Transaction transaction,
                         Dictionary<Integer, Currency> currencies,
                         Dictionary<Integer, String> accounts,
                         Dictionary<Integer, String> receivers,
                         Dictionary<Integer, String> categories,
                         Dictionary<Integer, String> projects,
                         boolean hasSplits,
                         boolean hasLocation,
                         boolean hasImages,
                         boolean isActive) {
            this.transaction = transaction;

            mTypeIcon.setImageResource(
                    transaction.getAmount().compareTo(BigDecimal.ZERO) > 0 ?
                            R.drawable.ic_arrow_income_24dp :
                            R.drawable.ic_arrow_expense_24dp);
            mLocationIcon.setVisibility(hasLocation ? View.VISIBLE : View.GONE);
            mImagesIcon.setVisibility(hasImages ? View.VISIBLE : View.GONE);
            mConfirmIcon.setVisibility(transaction.isConfirmed() ? View.VISIBLE : View.GONE);
            int year = DateTimeHelper.getYear(this.transaction.getDate());
            if (year != DateTimeHelper.getYear()) {
                mYearTextView.setText(String.format(Locale.getDefault(), "%d", year));//Integer.toString(year));
                mYearTextView.setVisibility(View.VISIBLE);
            } else {
                mYearTextView.setVisibility(View.GONE);
            }
            mDateTextView.setText(mDateFormat.format(this.transaction.getDate()));
            if (mShowTime) {
                mTimeTextView.setText(mTimeFormat.format(this.transaction.getDate()));
            }
            if (this.transaction.getNumber() != null && this.transaction.getNumber().trim().length() > 0) {
                mNumberTextView.setVisibility(View.VISIBLE);
                mNumberTextView.setText(this.transaction.getNumber().trim());
            } else {
                mNumberTextView.setVisibility(View.GONE);
            }
            mAmountTextView.setText(currencies.get(this.transaction.getAccountId()).amountToText(this.transaction.getAmount()));
            if (this.transaction.getAmount().compareTo(BigDecimal.ZERO) < 0) {
                mAmountTextView.setTextColor(getColor(mActivity, R.color.amountNegative));
            } else {
                mAmountTextView.setTextColor(getColor(mActivity, R.color.amountPositive));
            }
            mAccountTextView.setText(accounts.get(this.transaction.getAccountId()));
            if (this.transaction.getReceiverId() != null) {
                mReceiverTextView.setText(receivers.get(this.transaction.getReceiverId()));
                mReceiverTextView.setVisibility(View.VISIBLE);
            } else {
                mReceiverTextView.setVisibility(View.GONE);
            }
            if (this.transaction.getCategoryId() != null) {
                mCategoryTextView.setText(categories.get(this.transaction.getCategoryId()));
                mCategoryTextView.setVisibility(View.VISIBLE);
            } else {
                if (hasSplits) {
                    mCategoryTextView.setText(getString(R.string.has_splits_text));
                    mCategoryTextView.setVisibility(View.VISIBLE);
                } else {
                    mCategoryTextView.setVisibility(View.GONE);
                }
            }
            if (this.transaction.getProjectId() != null) {
                mProjectTextView.setText(projects.get(this.transaction.getProjectId()));
                mProjectTextView.setVisibility(View.VISIBLE);
            } else {
                mProjectTextView.setVisibility(View.GONE);
            }
            String memo = this.transaction.getMemo() != null ? this.transaction.getMemo().trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n") : "";
            if (memo.length() > 0) {
                memo = MemoTemplatesHelper.processTemplates(mActivity, memo,
                        this.transaction.getDate());
                mMemoTextView.setText(memo);
                mMemoTextView.setVisibility(View.VISIBLE);
            } else {
                mMemoTextView.setVisibility(View.GONE);
            }
            itemView.setActivated(isActive);
            selectionImageView.setVisibility(isActive ? View.VISIBLE : View.GONE);
        }

        public void onClick(View view) {
            if (mCanEditTransactions) {
                Intent transactionIntent = TransactionActivity.newIntent(mActivity, transaction.getId());
                mActivity.startActivity(transactionIntent);
            }
        }

        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (mHasContextMenu) {
                MenuInflater inflater = mActivity.getMenuInflater();
                inflater.inflate(R.menu.context_menu_transaction_item, contextMenu);
                MenuItem confirmMenuItem = contextMenu.findItem(R.id.transaction_item_menu_confirm);
                if (confirmMenuItem != null) {
                    confirmMenuItem.setVisible(!transaction.isConfirmed());
                }
            }
        }

    }

    private class TransferHolder extends RecyclerView.ViewHolder {
        private Transaction transaction;
        private ImageView selectionImageView;
        private TextView mDateTextView;
        private TextView mTimeTextView;
        private TextView mYearTextView;
        private TextView mNumberTextView;
        private TextView mAmountTextView;
        private TextView mAccountTextView;
        private TextView mDestTextView;
        private TextView mSourceTextView;
        private TextView mProjectTextView;
        private TextView mMemoTextView;
        private ImageView mLocationIcon;
        private ImageView mImagesIcon;
        private ImageView mConfirmIcon;
        private SimpleDateFormat mDateFormat = new SimpleDateFormat("dd.MM", Locale.getDefault());
        private SimpleDateFormat mTimeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
        private boolean mShowTime;

        TransferHolder(LayoutInflater inflater, ViewGroup parent, boolean showTime,
                       @Nullable OnIdClickListener clickListener,
                       @Nullable OnIdClickListener longClickListener) {
            super(inflater.inflate(R.layout.list_item_transaction_transfer, parent, false));

            if (clickListener != null) {
                itemView.setOnClickListener(v -> clickListener.onClick(transaction.getId()));
            }
            if (longClickListener != null) {
                itemView.setOnLongClickListener(v -> {
                    longClickListener.onClick(transaction.getId());
                    return true;
                });
            }

            //mIconTextView = itemView.findViewById(R.id.transaction_icon);
            selectionImageView = itemView.findViewById(R.id.selection_icon);
            mDateTextView = itemView.findViewById(R.id.transfer_date);
            mTimeTextView = itemView.findViewById(R.id.transfer_time);
            mYearTextView = itemView.findViewById(R.id.transfer_date_year);
            mNumberTextView = itemView.findViewById(R.id.transfer_number);
            mAmountTextView = itemView.findViewById(R.id.transfer_amount);
            mAccountTextView = itemView.findViewById(R.id.transfer_account_name_or_balance);
            mDestTextView = itemView.findViewById(R.id.transfer_dest);
            mSourceTextView = itemView.findViewById(R.id.transfer_source);
            mProjectTextView = itemView.findViewById(R.id.transfer_project);
            mMemoTextView = itemView.findViewById(R.id.transfer_memo);
            mLocationIcon = itemView.findViewById(R.id.transfer_icon_location);
            mImagesIcon = itemView.findViewById(R.id.transfer_icon_images);
            mConfirmIcon = itemView.findViewById(R.id.transfer_icon_confirm);
            mShowTime = showTime;
            mTimeTextView.setVisibility(mShowTime ? View.VISIBLE : View.GONE);
        }

        public void bind(Transaction transaction,
                         Transaction otherTransaction,
                         MoneyWalletDatabase db,
                         Dictionary<Integer, Currency> currencies,
                         Dictionary<Integer, String> accounts,
                         Dictionary<Integer, String> projects,
                         boolean hasLocation,
                         boolean hasImages,
                         boolean isActive) {
            this.transaction = transaction;

            mLocationIcon.setVisibility(hasLocation ? View.VISIBLE : View.GONE);
            mImagesIcon.setVisibility(hasImages ? View.VISIBLE : View.GONE);
            mConfirmIcon.setVisibility(transaction.isConfirmed() ? View.VISIBLE : View.GONE);
            int year = DateTimeHelper.getYear(this.transaction.getDate());
            if (year != DateTimeHelper.getYear()) {
                mYearTextView.setText(String.format(Locale.getDefault(), "%d", year));//Integer.toString(year));
                mYearTextView.setVisibility(View.VISIBLE);
            } else {
                mYearTextView.setVisibility(View.GONE);
            }
            mDateTextView.setText(mDateFormat.format(this.transaction.getDate()));
            if (mShowTime) {
                mTimeTextView.setText(mTimeFormat.format(this.transaction.getDate()));
            }
            if (this.transaction.getNumber() != null && this.transaction.getNumber().trim().length() > 0) {
                mNumberTextView.setVisibility(View.VISIBLE);
                mNumberTextView.setText(this.transaction.getNumber().trim());
            } else {
                mNumberTextView.setVisibility(View.GONE);
            }
            mAmountTextView.setText(currencies.get(this.transaction.getAccountId()).amountToText(this.transaction.getAmount()));
            mAccountTextView.setText(accounts.get(this.transaction.getAccountId()));
            Account account = db.getAccountDao().get(this.transaction.getAccountId());
            if (account != null && account.getType() == AccountType.Loan) {
                if (this.transaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                    mSourceTextView.setText(
                            getString(R.string.transfer_from_debt_to_account_positive)
                    );
                } else {
                    mSourceTextView.setText(
                            getString(R.string.transfer_from_debt_to_account_negative)
                    );
                }
                mDestTextView.setText(
                        String.format(
                                "[%s]",
                                accounts.get(otherTransaction.getAccountId())
                        )
                );
            } else if (otherTransaction != null) {
                if (db.getTransactionDao().getTransactionAccountType(otherTransaction.getAccountId())
                        == AccountType.Loan) {
                    if (this.transaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                        mSourceTextView.setText(
                                getString(R.string.transfer_from_account_to_debt_positive)
                        );
                    } else {
                        mSourceTextView.setText(
                                getString(R.string.transfer_from_account_to_debt_negative)
                        );
                    }
                    mDestTextView.setText(
                            String.format(
                                    "[%s]",
                                    accounts.get(otherTransaction.getAccountId())
                            )
                    );
                } else {
                    mDestTextView.setText(
                            String.format(
                                    getString(this.transaction.getAmount().compareTo(BigDecimal.ZERO) < 0 ? R.string.transfer_source : R.string.transfer_dest),
                                    accounts.get(this.transaction.getAccountId())
                            )
                    );
                    mSourceTextView.setText(
                            String.format(
                                    getString(this.transaction.getAmount().compareTo(BigDecimal.ZERO) < 0 ? R.string.transfer_dest : R.string.transfer_source),
                                    accounts.get(otherTransaction.getAccountId())
                            )
                    );
                }
            }

            if (this.transaction.getProjectId() != null) {
                mProjectTextView.setText(projects.get(this.transaction.getProjectId()));
                mProjectTextView.setVisibility(View.VISIBLE);
            } else {
                mProjectTextView.setVisibility(View.GONE);
            }
            String memo = this.transaction.getMemo() != null ? this.transaction.getMemo().trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n") : "";
            if (memo.length() > 0) {
                memo = MemoTemplatesHelper.processTemplates(mActivity, memo,
                        this.transaction.getDate());
                mMemoTextView.setText(memo);
                mMemoTextView.setVisibility(View.VISIBLE);
            } else {
                mMemoTextView.setVisibility(View.GONE);
            }
            itemView.setActivated(isActive);
            selectionImageView.setVisibility(isActive ? View.VISIBLE : View.GONE);
        }

        public void onClick(View view) {
            if (mCanEditTransactions) {
                Intent transactionIntent = TransactionActivity.newIntent(mActivity, transaction.getId());
                mActivity.startActivity(transactionIntent);
            }
        }

        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (mHasContextMenu) {
                MenuInflater inflater = mActivity.getMenuInflater();
                inflater.inflate(R.menu.context_menu_transaction_item, contextMenu);
                MenuItem confirmMenuItem = contextMenu.findItem(R.id.transaction_item_menu_confirm);
                if (confirmMenuItem != null) {
                    confirmMenuItem.setVisible(!transaction.isConfirmed());
                }
            }
        }

    }
}
