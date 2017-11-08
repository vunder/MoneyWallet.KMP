package ru.alexeystarchikov.moneywallet;


import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.support.design.widget.CollapsingToolbarLayout;
import android.support.v4.app.Fragment;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.support.v7.widget.Toolbar;
import android.util.Log;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.TransactionDao;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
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

    RecyclerView mTransactionRecyclerView;
    private TransactionAdapter mAdapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_account_details, container, false);
        mTransactionRecyclerView = view.findViewById(R.id.account_details_transaction_recycler_view);
        mTransactionRecyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));
        ((CollapsingToolbarLayout)view.findViewById(R.id.account_details_collapsing)).setTitle(mAccount.getName());

        //Setting toolbar
        Toolbar toolbar = view.findViewById(R.id.account_details_toolbar);
        ((SingleFragmentActivity)getActivity()).setSupportActionBar(toolbar);

        view.findViewById(R.id.account_details_no_transactions).setVisibility(
                MoneyWalletDatabase.getInstance(getContext().getApplicationContext()).getTransactionDao()
                        .getCountForAccount(mAccount.getId()) == 0 ?
                        View.VISIBLE :
                        View.GONE
        );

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
                default:
                    imageView.setImageResource(android.R.color.transparent);
                    break;
            }
        }
        view.findViewById(R.id.account_details_new_transaction).setOnClickListener(v -> {
            Intent transactionIntent = TransactionActivity.newIntent(getActivity());
            startActivity(transactionIntent);
        });

        updateUI();

        return view;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.account_details_menu_edit:
                Toast.makeText(getContext(), "Editing account " + mAccount.getName(), Toast.LENGTH_SHORT).show();
                return true;
            case R.id.account_details_menu_delete:
                Toast.makeText(getContext(), "Deleting account " + mAccount.getName(), Toast.LENGTH_SHORT).show();
                return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void updateUI() {
        //Getting list of transactions and initializing RecyclerView
        TransactionDao transactionsDao = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getTransactionDao();
        mAdapter = new TransactionAdapter(transactionsDao);
        mTransactionRecyclerView.setAdapter(mAdapter);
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
        Transaction transaction = mAdapter.mTransactionList.get(position).Transaction;
        switch (item.getItemId()) {
            case R.id.transaction_item_menu_edit:
                Intent transactionIntent = TransactionActivity.newIntent(getActivity(), transaction.getId());
                startActivity(transactionIntent);
                return true;
            case R.id.transaction_item_menu_delete:
                Toast.makeText(getContext(), "Delete transaction #" + transaction.getAmount().toString(), Toast.LENGTH_SHORT).show();
                return true;
        }
        return super.onContextItemSelected(item);
    }

    private class TransactionHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener, View.OnCreateContextMenuListener {

        private Transaction mTransaction;
        private TextView mDateTextView;
        private TextView mYearTextView;
        private TextView mNumberTextView;
        private ImageView mIconTextView;
        private TextView mAmountTextView;
        private TextView mAccountTextView;
        private TextView mReceiverTextView;
        private TextView mCategoryTextView;
        private TextView mProjectTextView;
        private TextView mMemoTextView;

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
        }

        public void bind(Transaction transaction,
                         Dictionary<Integer, Currency> currencies,
                         Dictionary<Integer, String> accounts,
                         Dictionary<Integer, String> receivers,
                         Dictionary<Integer, String> categories,
                         Dictionary<Integer, String> projects) {
            mTransaction = transaction;

            int year = DateTimeHelper.getYear(mTransaction.getDate());
            if (year != DateTimeHelper.getYear()) {
                mYearTextView.setText(Integer.toString(year));
                mYearTextView.setVisibility(View.VISIBLE);
            } else {
                mYearTextView.setVisibility(View.GONE);
            }
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM");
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
                mCategoryTextView.setVisibility(View.GONE);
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
            Intent transactionIntent = TransactionActivity.newIntent(getActivity(), mTransaction.getId());
            startActivity(transactionIntent);
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            MenuInflater inflater = getActivity().getMenuInflater();
            inflater.inflate(R.menu.context_menu_transaction_item, contextMenu);
        }

    }

    private class TransferHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener, View.OnCreateContextMenuListener {

        private Transaction mTransaction;
        private Transaction mOtherTransaction;
        private TextView mDateTextView;
        private TextView mYearTextView;
        private TextView mNumberTextView;
        private ImageView mIconTextView;
        private TextView mAmountTextView;
        private TextView mAccountTextView;
        private TextView mDestTextView;
        private TextView mSourceTextView;
        private TextView mProjectTextView;
        private TextView mMemoTextView;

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
        }

        public void bind(Transaction transaction,
                         Transaction otherTransaction,
                         Dictionary<Integer, Currency> currencies,
                         Dictionary<Integer, String> accounts,
                         Dictionary<Integer, String> projects) {
            mTransaction = transaction;
            mOtherTransaction = otherTransaction;

            int year = DateTimeHelper.getYear(mTransaction.getDate());
            if (year != DateTimeHelper.getYear()) {
                mYearTextView.setText(Integer.toString(year));
                mYearTextView.setVisibility(View.VISIBLE);
            } else {
                mYearTextView.setVisibility(View.GONE);
            }
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM");
            mDateTextView.setText(dateFormat.format(mTransaction.getDate()));
            if (mTransaction.getNumber() != null && mTransaction.getNumber().trim().length() > 0) {
                mNumberTextView.setVisibility(View.VISIBLE);
                mNumberTextView.setText(mTransaction.getNumber().trim());
            } else {
                mNumberTextView.setVisibility(View.GONE);
            }
            mAmountTextView.setText(currencies.get(mTransaction.getAccountId()).amountToText(mTransaction.getAmount().abs()));
            mAccountTextView.setText(accounts.get(mTransaction.getAccountId()));
            mDestTextView.setText(
                    String.format(
                            getString(R.string.transfer_dest),
                            accounts.get(mOtherTransaction.getAccountId())
                    )
            );
            mSourceTextView.setText(
                    String.format(
                            getString(R.string.transfer_source),
                            accounts.get(mTransaction.getAccountId())
                    )
            );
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
            Intent transactionIntent = TransactionActivity.newIntent(getActivity(), mTransaction.getId());
            startActivity(transactionIntent);
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            MenuInflater inflater = getActivity().getMenuInflater();
            inflater.inflate(R.menu.context_menu_transaction_item, contextMenu);
        }

    }

    private final class TransactionListItem {

        public TransactionListItem(Transaction transaction) {
            this.Transaction = transaction;
            this.OtherTransaction = null;
        }

        public Transaction Transaction;
        public Transaction OtherTransaction;

    }

    private class TransactionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

        private TransactionDao mTransactionsDao;
        private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();
        private Dictionary<Integer, String> mAccounts = new Hashtable<>();
        private Dictionary<Integer, String> mReceivers = new Hashtable<>();
        private Dictionary<Integer, String> mCategories = new Hashtable<>();
        private Dictionary<Integer, String> mProjects = new Hashtable<>();
        private int mPosMin = 0;
        private int mPosMax = 29;
        private List<TransactionListItem> mTransactionList = new ArrayList<>();
        private final int WINDOWS_SIZE = 100;
        private final int INCREMENT = 25;

        private int mPosition;

        public int getPosition() {
            return mPosition;
        }

        public void setPosition(int value) {
            mPosition = value;
        }

        public TransactionAdapter(TransactionDao transactionsDao) {
            mTransactionsDao = transactionsDao;
            fillList();
        }

        private void fillList() {
            for (Transaction transaction : mTransactionsDao.getForAccount(mAccount.getId(), mPosMax - mPosMin + 1, mPosMin)) {
                TransactionListItem listItem = new TransactionListItem(transaction);
                mTransactionList.add(listItem);
                if (transaction.getOtherTransactionId() != null) {
                    listItem.OtherTransaction = mTransactionsDao.get(transaction.getOtherTransactionId());
                }
            }
        }

        private void updateTop(int maxValue) {
            for (Transaction transaction : mTransactionsDao.getForAccount(mAccount.getId(), maxValue - mPosMax, mPosMax + 1)) {
                TransactionListItem listItem = new TransactionListItem(transaction);
                mTransactionList.add(listItem);
                if (transaction.getOtherTransactionId() != null) {
                    listItem.OtherTransaction = mTransactionsDao.get(transaction.getOtherTransactionId());
                }
            }
            if (maxValue - mPosMin >= WINDOWS_SIZE) {
                while (mTransactionList.size() > WINDOWS_SIZE) {
                    mTransactionList.remove(0);
                }
                mPosMin = maxValue - WINDOWS_SIZE + 1;
            }
            mPosMax = maxValue;
        }

        private void updateBottom(int minValue) {
            if (mPosMax - minValue >= WINDOWS_SIZE) {
                while (mTransactionList.size() > WINDOWS_SIZE) {
                    mTransactionList.remove(mTransactionList.size() - 1);
                }
                mPosMax = minValue + WINDOWS_SIZE;
            }
            int index = 0;
            for (Transaction transaction : mTransactionsDao.getForAccount(mAccount.getId(), mPosMin - minValue, minValue)) {
                TransactionListItem listItem = new TransactionListItem(transaction);
                mTransactionList.add(index++, listItem);
                if (transaction.getOtherTransactionId() != null) {
                    listItem.OtherTransaction = mTransactionsDao.get(transaction.getOtherTransactionId());
                }
            }
            mPosMin = minValue;
        }

        @Override
        public int getItemCount() {
            return mTransactionsDao.getCountForAccount(mAccount.getId());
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

        private void checkPosition(int position) {
            if (position > mPosMax) {
                updateTop(position + INCREMENT);
            } else if (position < mPosMin) {
                updateBottom(Math.max(0, position - INCREMENT));
            }
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, final int position) {
            checkPosition(position);
            TransactionListItem transaction = mTransactionList.get(position - mPosMin);
            processCurrencyForAccount(transaction.Transaction.getAccountId());
            processAccount(transaction.Transaction.getAccountId());
            if (transaction.OtherTransaction != null) {
                processCurrencyForAccount(transaction.OtherTransaction.getAccountId());
                processAccount(transaction.OtherTransaction.getAccountId());
                if (transaction.OtherTransaction.getProjectId() != null) {
                    processProject(transaction.OtherTransaction.getProjectId());
                }
            } else {
                if (transaction.Transaction.getReceiverId() != null) {
                    processReceiver(transaction.Transaction.getReceiverId());
                }
                if (transaction.Transaction.getCategoryId() != null) {
                    processCategory(transaction.Transaction.getCategoryId());
                }
            }
            if (transaction.Transaction.getProjectId() != null) {
                processProject(transaction.Transaction.getProjectId());
            }
            if (transaction.OtherTransaction == null) {
                ((TransactionHolder)holder).bind(transaction.Transaction,
                        mCurrencies, mAccounts, mReceivers, mCategories, mProjects);
            } else {
                ((TransferHolder)holder).bind(transaction.Transaction, transaction.OtherTransaction,
                        mCurrencies, mAccounts, mProjects);
            }
            holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    setPosition(position);
                    return false;
                }
            });
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getActivity());
            if (viewType == 1)
                return new TransferHolder(layoutInflater, parent);
            return new TransactionHolder(layoutInflater, parent);
        }

        @Override
        public int getItemViewType(int position) {
            checkPosition(position);
            try {
                if (mTransactionList.get(position - mPosMin).OtherTransaction != null)
                    return 1;
            } catch (Exception exception) {
                Log.d(TAG, "Index error. Count=" + mTransactionList.size() + " pos=" + position + " min=" + mPosMin + " max=" + mPosMax);
                return 0;
            }
            return 0;
        }
    }

}
