package ru.alexeystarchikov.moneywallet;


import android.os.Bundle;
import android.support.v4.app.Fragment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;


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
    private String mParam1;
    private Account mAccount;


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
                    .getAccountsDao()
                    .get(accountId);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_account_details, container, false);
    }

}
