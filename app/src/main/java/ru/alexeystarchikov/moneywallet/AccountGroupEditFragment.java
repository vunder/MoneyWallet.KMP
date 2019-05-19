package ru.alexeystarchikov.moneywallet;

import android.app.Activity;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class AccountGroupEditFragment extends Fragment {

    private static final String ARG_ACCOUNT_GROUP_ID = "ARG_ACCOUNT_GROUP_ID";

    public static AccountGroupEditFragment newInstance(int accountGroupId) {
        AccountGroupEditFragment fragment = new AccountGroupEditFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_ACCOUNT_GROUP_ID, accountGroupId);
        fragment.setArguments(args);
        return fragment;
    }

    private int mGroupId;
    @Inject
    MoneyWalletDatabase mDatabase;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            mGroupId = getArguments().getInt(ARG_ACCOUNT_GROUP_ID, 0);
        }

        Activity activity = getActivity();
        if (activity != null) {
            ((App) activity.getApplication()).getAppComponent().inject(this);
            activity.setTitle(mGroupId > 0 ? R.string.account_group_edit_title : R.string.account_group_create_title);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = super.onCreateView(inflater, container, savedInstanceState);

        setHasOptionsMenu(true);
        if (getActivity() != null) {
            ActionBar actionbar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionbar != null) {
                actionbar.setDisplayHomeAsUpEnabled(true);
            }
        }

        return view;
    }
}
