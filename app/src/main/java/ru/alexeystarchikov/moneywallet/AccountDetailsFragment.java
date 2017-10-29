package ru.alexeystarchikov.moneywallet;


import android.os.Bundle;
import android.support.design.widget.CollapsingToolbarLayout;
import android.support.v4.app.Fragment;
import android.support.v4.content.ContextCompat;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.support.v7.widget.Toolbar;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.math.BigDecimal;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.TransactionDao;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Transaction;


/**
 * A simple {@link Fragment} subclass.
 * Use the {@link AccountDetailsFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class AccountDetailsFragment extends Fragment {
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
        //setHasOptionsMenu(true);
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

    private class TransactionHolder extends RecyclerView.ViewHolder {

        private TextView mIdTextView;
        private TextView mAmountTextView;
        private Transaction mTransaction;

        public TransactionHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_account_transaction, parent, false));

//            itemView.setOnClickListener(this);
            mIdTextView = (TextView)itemView.findViewById(R.id.account_transaction_id);
            mAmountTextView = (TextView)itemView.findViewById(R.id.account_transaction_amount);
        }

        public void bind(Transaction transaction) {
            mTransaction = transaction;
            mIdTextView.setText("id=" + mTransaction.getId());
            mAmountTextView.setText(mCurrency.amountToText(mTransaction.getAmount()));
            if (mTransaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                mAmountTextView.setTextColor(ContextCompat.getColor(getContext(), R.color.amountPositive));
            } else {
                mAmountTextView.setTextColor(ContextCompat.getColor(getContext(), R.color.amountNegative));
            }
//            mIsMainCurrencyTextView.setVisibility(mCurrency.isMain() ? View.VISIBLE : View.GONE);
        }

    }

    private class TransactionAdapter extends RecyclerView.Adapter<TransactionHolder> {

        private TransactionDao mTransactionsDao;
        private int mPosMin = 0;
        private int mPosMax = 29;
        private List<Transaction> mTransactionList;
        private final int WINDOWS_SIZE = 100;
        private final int INCREMENT = 25;

        public TransactionAdapter(TransactionDao transactionsDao) {
            mTransactionsDao = transactionsDao;
            mTransactionList = mTransactionsDao.getForAccount(mAccount.getId(), mPosMax - mPosMin + 1, mPosMin);
        }

        @Override
        public int getItemCount() {
            return mTransactionsDao.getCountForAccount(mAccount.getId());
        }

        @Override
        public void onBindViewHolder(TransactionHolder holder, int position) {
            if (position > mPosMax) {
                mPosMax = position + INCREMENT;
                if (mPosMax - mPosMin > WINDOWS_SIZE) {
                    mPosMin = mPosMax - WINDOWS_SIZE;
                }
                mTransactionList = mTransactionsDao.getForAccount(mAccount.getId(), mPosMax - mPosMin + 1, mPosMin);
            } else if (position < mPosMin) {
                mPosMin = Math.max(0, position - INCREMENT);
                if (mPosMax - mPosMin > WINDOWS_SIZE) {
                    mPosMax = mPosMin + WINDOWS_SIZE - 1;
                }
                mTransactionList = mTransactionsDao.getForAccount(mAccount.getId(), mPosMax - mPosMin + 1, mPosMin);
            }
            Transaction transaction = mTransactionList.get(position - mPosMin);
            holder.bind(transaction);
        }

        @Override
        public TransactionHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getActivity());
            return new TransactionHolder(layoutInflater, parent);
        }

    }

}
