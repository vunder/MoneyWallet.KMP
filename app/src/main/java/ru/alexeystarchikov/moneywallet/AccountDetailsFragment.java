package ru.alexeystarchikov.moneywallet;


import android.app.AlertDialog;
import android.arch.lifecycle.LiveData;
import android.arch.paging.PagedList;
import android.arch.paging.PagedListAdapter;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.design.widget.CollapsingToolbarLayout;
import android.support.v4.app.Fragment;
import android.support.v4.app.NavUtils;
import android.support.v7.app.ActionBar;
import android.support.v7.recyclerview.extensions.DiffCallback;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.support.v7.widget.SearchView;
import android.support.v7.widget.Toolbar;
import android.util.Log;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Cloud.Models.TransactionModel;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.TransactionDao;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.AccountType;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Services.SynchronizationService;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;

import static android.support.v4.content.ContextCompat.getColor;


/**
 * A simple {@link Fragment} subclass.
 * Use the {@link AccountDetailsFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class AccountDetailsFragment extends Fragment {

    private static final String TAG = AccountDetailsFragment.class.getName();

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_ACCOUNT_ID = "ACCOUNT_ID";

    // TODO: Rename and change types of parameters
    private Account mAccount;
    private Currency mCurrency;

    public AccountDetailsFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param accountId Parameter 1.
     * @return A new instance of fragment AccountDetailsFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static AccountDetailsFragment newInstance(int accountId) {
        AccountDetailsFragment fragment = new AccountDetailsFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_ACCOUNT_ID, accountId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            int accountId = getArguments().getInt(ARG_ACCOUNT_ID);
            mAccount = MoneyWalletDatabase
                    .getInstance(getContext().getApplicationContext())
                    .getAccountDao()
                    .get(accountId);
            mCurrency = MoneyWalletDatabase
                    .getInstance(getContext().getApplicationContext())
                    .getCurrencyDao()
                    .get(mAccount.getCurrencyId());
            getActivity().setTitle(mAccount.getName());
        }
    }

    private RecyclerView mTransactionRecyclerView;
    private TransactionAdapter mAdapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_account_details, container, false);

        bindView(view);

        return view;
    }

    private void bindView(View view) {
        //Setting toolbar
        Toolbar toolbar = view.findViewById(R.id.account_details_toolbar);
        ((SingleFragmentActivity)getActivity()).setSupportActionBar(toolbar);

        final ActionBar actionBar = ((SingleFragmentActivity)getActivity()).getSupportActionBar();
        if (actionBar != null) {
            //actionBar.setHomeAsUpIndicator(R.drawable.ic_menu_white_24dp);
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        mTransactionRecyclerView = view.findViewById(R.id.account_details_transaction_recycler_view);
        mTransactionRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        ImageView imageView = view.findViewById(R.id.account_details_image);
        if (mAccount.hasImage()) {
            Bitmap bmp = BitmapFactory.decodeByteArray(mAccount.getImage(), 0,
                    mAccount.getImage().length);
            imageView.setImageBitmap(bmp);
        } else {
            switch (mAccount.getType()) {
                case BankAccount:
                    imageView.setImageResource(R.mipmap.account_type_bankaccount);
                    break;
                case Cash:
                    imageView.setImageResource(R.mipmap.account_type_cash);
                    break;
                case Credit:
                    imageView.setImageResource(R.mipmap.account_type_bankload);
                    break;
                case CreditCard:
                    imageView.setImageResource(R.mipmap.account_type_creditcard);
                    break;
                case DebitCard:
                    imageView.setImageResource(R.mipmap.account_type_debitcard);
                    break;
                case Investments:
                    imageView.setImageResource(R.mipmap.account_type_investments);
                    break;
                case Loan:
                    imageView.setImageResource(R.mipmap.account_type_loan);
                    break;
                case Other:
                    imageView.setImageResource(R.mipmap.account_type_other);
                    break;
                default:
                    imageView.setImageResource(android.R.color.transparent);
                    break;
            }
        }

        view.findViewById(R.id.account_details_new_transaction).setOnClickListener(v -> {
            Intent transactionIntent = TransactionActivity.newIntent(getContext());
            startActivity(transactionIntent);
        });

        MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(getContext().getApplicationContext());

        if (mAccount.getBalance() == null) {
            mAccount.setBalance(BigDecimal.valueOf(db.getAccountDao().getBalance(mAccount.getId())));
        }

        db.getAccountDao().getLive(mAccount.getId())
                .observe(this, account ->
                {
                    if (account == null)
                        return;

                    mAccount = account;
                    mCurrency = db.getCurrencyDao().getForAccount(mAccount.getId());

                    ((CollapsingToolbarLayout)view.findViewById(R.id.toolbar_layout)).setTitle(account.getName());

                    TextView balanceTextView = view.findViewById(R.id.account_details_balance);
                    balanceTextView.setText(mCurrency.amountToText(account.getBalance()));
                    TextView confirmedBalanceTextView = view.findViewById(R.id.account_details_confirmed_balance);
                    LinearLayout confirmedBalanceLayout = view.findViewById(R.id.account_details_confirmed_balance_layout);
                    if (account.getType() == AccountType.BankAccount ||
                            account.getType() == AccountType.CreditCard ||
                            account.getType() == AccountType.DebitCard) {
                        confirmedBalanceLayout.setVisibility(View.VISIBLE);
                        confirmedBalanceTextView.setText(
                                mCurrency.amountToText(
                                        BigDecimal.valueOf(
                                                MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                                                        .getAccountDao()
                                                        .getConfirmedBalance(account.getId())
                                        )
                                )
                        );
                    } else {
                        confirmedBalanceLayout.setVisibility(View.GONE);
                    }

                    TextView memoTextView = view.findViewById(R.id.account_details_memo);
                    if (account.getDescription() != null && account.getDescription().trim().length() > 0) {
                        memoTextView.setVisibility(View.VISIBLE);
                        memoTextView.setText(account.getDescription().trim());
                    } else {
                        memoTextView.setVisibility(View.GONE);
                    }
                });

        updateUI(view);
    }


    private void updateUI(View view) {
        //Getting list of transactions and initializing RecyclerView
        TransactionDao transactionsDao = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getTransactionDao();
        mAdapter = new TransactionAdapter(transactionsDao);
        mAdapter.transactionsList.observe(this, pagedList ->
        {
            mAdapter.setList(pagedList);
            view.findViewById(R.id.account_details_no_transactions).setVisibility(
                    MoneyWalletDatabase.getInstance(getContext().getApplicationContext()).getTransactionDao()
                            .getCountForAccount(mAccount.getId()) == 0 ?
                            View.VISIBLE :
                            View.GONE
            );
        });
        mTransactionRecyclerView.setAdapter(mAdapter);
    }

    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_account_details, menu);

        SearchView searchView = (SearchView)menu.findItem(R.id.account_details_menu_search).getActionView();
        searchView.setSubmitButtonEnabled(true);
        searchView.setOnQueryTextListener(onQueryTextListener);
    }

    private SearchView.OnQueryTextListener onQueryTextListener =
            new SearchView.OnQueryTextListener() {
                @Override
                public boolean onQueryTextSubmit(String s) {
                    return false;
                }

                @Override
                public boolean onQueryTextChange(String s) {
                    return false;
                }
            };

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                if (getActivity() != null) {
                    getActivity().onBackPressed();
                }
                return true;
            case R.id.account_details_menu_edit:
                Intent accountEditIntent = AccountEditActivity.newIntent(getContext(), mAccount.getId());
                startActivity(accountEditIntent);
                return true;
            case R.id.account_details_menu_delete:
                new AlertDialog.Builder(getContext())
                        .setTitle(R.string.account_delete_title)
                        .setPositiveButton(R.string.account_delete_button_yes, (dialogInterface, what) -> {})
                        .setNegativeButton(R.string.dialog_cancel, null)
                        .setCancelable(true)
                        .setMessage(String.format(getString(R.string.account_delete_message), mAccount.getName()))
                        .show();
                MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(getContext().getApplicationContext());
                List<Integer> ids = db.getAccountDao().getRelatedAccounts(mAccount.getId());
                db.getAccountDao().remove(mAccount);
                for (int i = 0; i < ids.size(); ++i) {
                    Account otherAccount = db.getAccountDao().get(ids.get(i));
                    otherAccount.setBalance(BigDecimal.valueOf(db.getAccountDao().getBalance(otherAccount.getId())));
                    db.getAccountDao().update(otherAccount);
                }
                getActivity().onBackPressed();
                return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        int position = -1;
        try {
            position = mAdapter.getPosition();
        } catch (Exception e) {
            Log.d(TAG, e.getLocalizedMessage(), e);
            return super.onContextItemSelected(item);
        }
        Transaction transaction = mAdapter.getCurrentList().get(position);
        if (transaction != null && getContext() != null) {
            switch (item.getItemId()) {
                case R.id.transaction_item_menu_edit:
                    Intent transactionIntent = TransactionActivity.newIntent(getContext(), transaction.getId());
                    startActivity(transactionIntent);
                    return true;
                case R.id.transaction_item_menu_delete:
                    MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(getContext().getApplicationContext());
                    Currency currency = db.getCurrencyDao().getForAccount(transaction.getAccountId());
                    int finalPosition = position;
                    new AlertDialog.Builder(getContext())
                            .setTitle(R.string.transaction_delete_title)
                            .setMessage(
                                    String.format(
                                            getString(R.string.transaction_delete_message),
                                            currency.amountToText(transaction.getAmount()),
                                            new SimpleDateFormat(
                                                    "dd.MM.yyyy",
                                                    Locale.getDefault()
                                            ).format(transaction.getDate())
                                    )
                            )
                            .setCancelable(true)
                            .setPositiveButton(R.string.dialog_yes, (d, w) ->
                            {
                                TransactionModel transactionModel = TransactionModel.toTransactionModel(transaction.getId(), getActivity());
                                SynchronizationService.getInstance(getActivity()).sendTransaction(transactionModel, null);
                                Account account = db.getAccountDao().get(transaction.getAccountId());
                                account.setBalance(account.getBalance().subtract(transaction.getAmount()));
                                db.getAccountDao().update(account);
                                if (transaction.getOtherTransactionId() != null) {
                                    Transaction otherTransaction = db.getTransactionDao().get(transaction.getOtherTransactionId());
                                    account = db.getAccountDao().get(otherTransaction.getAccountId());
                                    account.setBalance(account.getBalance().subtract(otherTransaction.getAmount()));
                                    db.getAccountDao().update(account);
                                    db.getTransactionDao().remove(otherTransaction);
                                }
                                db.getTransactionDao().remove(transaction);
                                mAdapter.notifyDataSetChanged();
                            })
                            .setNegativeButton(R.string.dialog_no, null)
                            .show();
                    return true;
                case R.id.transaction_item_menu_confirm:
                    return true;
                case R.id.transaction_item_menu_duplicate:
                    transactionIntent = TransactionActivity.newIntent(getContext(), transaction.getId(), true);
                    startActivity(transactionIntent);
                    return true;
                case R.id.transaction_item_menu_schedule:
                    return true;
            }
        }
        return super.onContextItemSelected(item);
    }

    private class TransactionHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener, View.OnCreateContextMenuListener {

        private Transaction mTransaction;
        private TextView mDateTextView;
        private TextView mYearTextView;
        private TextView mNumberTextView;
        private TextView mAmountTextView;
        private TextView mAccountTextView;
        private TextView mReceiverTextView;
        private TextView mCategoryTextView;
        private TextView mProjectTextView;
        private TextView mMemoTextView;
        private ImageView mLocationIcon;
        private ImageView mImagesIcon;

        public TransactionHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_transaction, parent, false));

            itemView.setOnClickListener(this);
            itemView.setOnCreateContextMenuListener(this);
            //mIconTextView = itemView.findViewById(R.id.transaction_icon);
            mDateTextView = itemView.findViewById(R.id.transaction_date);
            mYearTextView = itemView.findViewById(R.id.transaction_date_year);
            mNumberTextView = itemView.findViewById(R.id.transaction_number);
            mAmountTextView = itemView.findViewById(R.id.transaction_amount);
            mAccountTextView = itemView.findViewById(R.id.transaction_account_name_or_balance);
            mReceiverTextView = itemView.findViewById(R.id.transaction_receiver);
            mCategoryTextView = itemView.findViewById(R.id.transaction_category);
            mProjectTextView = itemView.findViewById(R.id.transaction_project);
            mMemoTextView = itemView.findViewById(R.id.transaction_memo);
            mLocationIcon = itemView.findViewById(R.id.transaction_icon_location);
            mImagesIcon = itemView.findViewById(R.id.transaction_icon_images);
        }

        public void bind(Transaction transaction,
                         Dictionary<Integer, Currency> currencies,
                         Dictionary<Integer, String> accounts,
                         Dictionary<Integer, String> receivers,
                         Dictionary<Integer, String> categories,
                         Dictionary<Integer, String> projects,
                         boolean hasSplits,
                         boolean hasLocation,
                         boolean hasImages) {
            mTransaction = transaction;

            mLocationIcon.setVisibility(hasLocation ? View.VISIBLE : View.GONE);
            mImagesIcon.setVisibility(hasImages ? View.VISIBLE : View.GONE);
            int year = DateTimeHelper.getYear(mTransaction.getDate());
            if (year != DateTimeHelper.getYear()) {
                mYearTextView.setText(Integer.toString(year));
                mYearTextView.setVisibility(View.VISIBLE);
            } else {
                mYearTextView.setVisibility(View.GONE);
            }
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM", Locale.getDefault());
            mDateTextView.setText(dateFormat.format(mTransaction.getDate()));
            if (mTransaction.getNumber() != null && mTransaction.getNumber().trim().length() > 0) {
                mNumberTextView.setVisibility(View.VISIBLE);
                mNumberTextView.setText(mTransaction.getNumber().trim());
            } else {
                mNumberTextView.setVisibility(View.GONE);
            }
            mAmountTextView.setText(currencies.get(mTransaction.getAccountId()).amountToText(mTransaction.getAmount()));
            if (mTransaction.getAmount().compareTo(BigDecimal.ZERO) < 0) {
                mAmountTextView.setTextColor(getColor(getContext(), R.color.amountNegative));
            } else {
                mAmountTextView.setTextColor(getColor(getContext(), R.color.amountPositive));
            }
            mAccountTextView.setText(accounts.get(mTransaction.getAccountId()));
            if (mTransaction.getReceiverId() != null) {
                mReceiverTextView.setText(receivers.get(mTransaction.getReceiverId()));
                mReceiverTextView.setVisibility(View.VISIBLE);
            } else {
                mReceiverTextView.setVisibility(View.GONE);
            }
            if (mTransaction.getCategoryId() != null) {
                mCategoryTextView.setText(categories.get(mTransaction.getCategoryId()));
                mCategoryTextView.setVisibility(View.VISIBLE);
            } else {
                if (hasSplits) {
                    mCategoryTextView.setText(getString(R.string.has_splits_text));
                    mCategoryTextView.setVisibility(View.VISIBLE);
                } else {
                    mCategoryTextView.setVisibility(View.GONE);
                }
            }
            if (mTransaction.getProjectId() != null) {
                mProjectTextView.setText(projects.get(mTransaction.getProjectId()));
                mProjectTextView.setVisibility(View.VISIBLE);
            } else {
                if (hasSplits) {
                    mProjectTextView.setText(getString(R.string.has_splits_text));
                    mProjectTextView.setVisibility(View.VISIBLE);
                } else {
                    mProjectTextView.setVisibility(View.GONE);
                }
            }
            String memo = mTransaction.getMemo() != null ? mTransaction.getMemo().trim() : "";
            if (memo.length() > 0) {
                memo = MemoTemplatesHelper.processTemplates(getContext(), memo,
                        mTransaction.getDate());
                mMemoTextView.setText(memo);
                mMemoTextView.setVisibility(View.VISIBLE);
            } else {
                mMemoTextView.setVisibility(View.GONE);
            }
        }

        @Override
        public void onClick(View view) {
            Intent transactionIntent = TransactionActivity.newIntent(getContext(), mTransaction.getId());
            startActivity(transactionIntent);
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            MenuInflater inflater = getActivity().getMenuInflater();
            inflater.inflate(R.menu.context_menu_transaction_item, contextMenu);
            contextMenu.findItem(R.id.transaction_item_menu_confirm).setVisible(!mTransaction.isConfirmed());
        }

    }

    private class TransferHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener, View.OnCreateContextMenuListener {

        private Transaction mTransaction;
        private Transaction mOtherTransaction;
        private TextView mDateTextView;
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

        public TransferHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_transaction_transfer, parent, false));

            itemView.setOnClickListener(this);
            itemView.setOnCreateContextMenuListener(this);
            //mIconTextView = itemView.findViewById(R.id.transaction_icon);
            mDateTextView = itemView.findViewById(R.id.transfer_date);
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
        }

        public void bind(Transaction transaction,
                         Transaction otherTransaction,
                         Dictionary<Integer, Currency> currencies,
                         Dictionary<Integer, String> accounts,
                         Dictionary<Integer, String> projects,
                         boolean hasLocation,
                         boolean hasImages) {
            mTransaction = transaction;
            mOtherTransaction = otherTransaction;

            mLocationIcon.setVisibility(hasLocation ? View.VISIBLE : View.GONE);
            mImagesIcon.setVisibility(hasImages ? View.VISIBLE : View.GONE);
            int year = DateTimeHelper.getYear(mTransaction.getDate());
            if (year != DateTimeHelper.getYear()) {
                mYearTextView.setText(Integer.toString(year));
                mYearTextView.setVisibility(View.VISIBLE);
            } else {
                mYearTextView.setVisibility(View.GONE);
            }
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM", Locale.getDefault());
            mDateTextView.setText(dateFormat.format(mTransaction.getDate()));
            if (mTransaction.getNumber() != null && mTransaction.getNumber().trim().length() > 0) {
                mNumberTextView.setVisibility(View.VISIBLE);
                mNumberTextView.setText(mTransaction.getNumber().trim());
            } else {
                mNumberTextView.setVisibility(View.GONE);
            }
            mAmountTextView.setText(currencies.get(mTransaction.getAccountId()).amountToText(mTransaction.getAmount()));
            mAccountTextView.setText(accounts.get(mTransaction.getAccountId()));
            if (mAccount.getType() == AccountType.Loan) {
                if (mTransaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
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
                                accounts.get(mOtherTransaction.getAccountId())
                        )
                );
            } else if (
            MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getTransactionDao()
                    .getTransactionAccountType(mOtherTransaction.getAccountId())
                == 6/*AccountType.Loan*/) {
                if (mTransaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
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
                                accounts.get(mOtherTransaction.getAccountId())
                        )
                );
            } else {
                mDestTextView.setText(
                        String.format(
                                getString(R.string.transfer_dest),
                                accounts.get(mTransaction.getAmount().compareTo(BigDecimal.ZERO) < 0 ? mOtherTransaction.getAccountId() : mTransaction.getAccountId())
                        )
                );
                mSourceTextView.setText(
                        String.format(
                                getString(R.string.transfer_source),
                                accounts.get(mTransaction.getAmount().compareTo(BigDecimal.ZERO) < 0 ? mTransaction.getAccountId() : mOtherTransaction.getAccountId())
                        )
                );
            }
            if (mTransaction.getProjectId() != null) {
                mProjectTextView.setText(projects.get(mTransaction.getProjectId()));
                mProjectTextView.setVisibility(View.VISIBLE);
            } else {
                mProjectTextView.setVisibility(View.GONE);
            }
            String memo = mTransaction.getMemo() != null ? mTransaction.getMemo().trim() : "";
            if (memo.length() > 0) {
                memo = MemoTemplatesHelper.processTemplates(getContext(), memo,
                        mTransaction.getDate());
                mMemoTextView.setText(memo);
                mMemoTextView.setVisibility(View.VISIBLE);
            } else {
                mMemoTextView.setVisibility(View.GONE);
            }
        }

        @Override
        public void onClick(View view) {
            Intent transactionIntent = TransactionActivity.newIntent(getContext(), mTransaction.getId());
            startActivity(transactionIntent);
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            MenuInflater inflater = getActivity().getMenuInflater();
            inflater.inflate(R.menu.context_menu_transaction_item, contextMenu);
            contextMenu.findItem(R.id.transaction_item_menu_confirm).setVisible(!mTransaction.isConfirmed());
        }

    }

    private class TransactionAdapter extends PagedListAdapter<Transaction, RecyclerView.ViewHolder> {

        private TransactionDao mTransactionsDao;
        private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();
        private Dictionary<Integer, String> mAccounts = new Hashtable<>();
        private Dictionary<Integer, String> mReceivers = new Hashtable<>();
        private Dictionary<Integer, String> mCategories = new Hashtable<>();
        private Dictionary<Integer, String> mProjects = new Hashtable<>();

        private int mPosition;

        public int getPosition() {
            return mPosition;
        }

        public void setPosition(int value) {
            mPosition = value;
        }

        public final LiveData<PagedList<Transaction>> transactionsList;

        public TransactionAdapter(TransactionDao transactionsDao) {
            super(new DiffCallback<Transaction>() {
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

            mTransactionsDao = transactionsDao;
            transactionsList = mTransactionsDao.getForAccount(mAccount.getId()).create(
                /* initial load position */ 0,
                    new PagedList.Config.Builder()
                            .setPageSize(50)
                            .setPrefetchDistance(50)
                            .build());
        }

        private void processCurrencyForAccount(int accountId) {
            Currency currency = mCurrencies.get(accountId);
            if (currency == null) {
                currency = MoneyWalletDatabase
                        .getInstance(getContext().getApplicationContext())
                        .getCurrencyDao()
                        .getForAccount(accountId);
                mCurrencies.put(accountId, currency);
            }
        }

        private void processAccount(int accountId) {
            String account = mAccounts.get(accountId);
            if (account == null) {
                account = MoneyWalletDatabase
                        .getInstance(getContext().getApplicationContext())
                        .getAccountDao()
                        .get(accountId)
                        .getName();
                mAccounts.put(accountId, account);
            }
        }

        private void processReceiver(int receiverId) {
            String receiver = mReceivers.get(receiverId);
            if (receiver == null) {
                receiver = MoneyWalletDatabase
                        .getInstance(getContext().getApplicationContext())
                        .getReceiverDao()
                        .get(receiverId)
                        .getName();
                mReceivers.put(receiverId, receiver);
            }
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

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, final int position) {
            Transaction transaction = getItem(position);
            Transaction otherTransaction = null;
            boolean hasSplits = false;
            boolean hasLocation = mTransactionsDao.hasLocation(transaction.getId());
            boolean hasImages = mTransactionsDao.hasImages(transaction.getId());
            processCurrencyForAccount(transaction.getAccountId());
            processAccount(transaction.getAccountId());
            if (transaction.getOtherTransactionId() != null) {
                otherTransaction = mTransactionsDao.get(transaction.getOtherTransactionId());
                processCurrencyForAccount(otherTransaction.getAccountId());
                processAccount(otherTransaction.getAccountId());
                if (otherTransaction.getProjectId() != null) {
                    processProject(otherTransaction.getProjectId());
                }
            } else {
                if (transaction.getReceiverId() != null) {
                    processReceiver(transaction.getReceiverId());
                }
                if (transaction.getCategoryId() != null) {
                    processCategory(transaction.getCategoryId());
                } else {
                    hasSplits = mTransactionsDao.hasSplits(transaction.getId());
                }
            }
            if (transaction.getProjectId() != null) {
                processProject(transaction.getProjectId());
            }
            if (otherTransaction == null) {
                ((TransactionHolder) holder).bind(transaction,
                        mCurrencies, mAccounts, mReceivers, mCategories, mProjects, hasSplits, hasLocation, hasImages);
            } else {
                ((TransferHolder) holder).bind(transaction, otherTransaction,
                        mCurrencies, mAccounts, mProjects, hasLocation, hasImages);
            }
            holder.itemView.setOnLongClickListener(v -> {
                setPosition(position);
                return false;
            });
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            if (viewType == 1)
                return new TransferHolder(layoutInflater, parent);
            return new TransactionHolder(layoutInflater, parent);
        }

        @Override
        public int getItemViewType(int position) {
            Transaction transaction = getItem(position);
            if (transaction.getOtherTransactionId() != null) {
                return 1;
            }
            return 0;
        }

    }

}
