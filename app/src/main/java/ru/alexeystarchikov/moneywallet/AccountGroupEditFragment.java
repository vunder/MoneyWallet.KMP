package ru.alexeystarchikov.moneywallet;

import android.app.Activity;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;

import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dialogs.AccountSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.ViewModels.AccountGroupEditViewModel;

import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class AccountGroupEditFragment extends Fragment implements OnBackPressed {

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
    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    private AccountGroupEditViewModel mViewModel;
    private Unbinder mUnbinder;
    private CompositeDisposable mDisposable = new CompositeDisposable();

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

        mViewModel = ViewModelProviders.of(this, mViewModelFactory).get(AccountGroupEditViewModel.class);
        mViewModel.setGroupId(mGroupId);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_account_group_edit, container, false);

        mUnbinder = ButterKnife.bind(this, view);

        bindView();

        setHasOptionsMenu(true);
        if (getActivity() != null) {
            ActionBar actionbar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionbar != null) {
                actionbar.setDisplayHomeAsUpEnabled(true);
            }
        }

        return view;
    }

    @Override
    public void onDestroyView() {
        mDisposable.dispose();
        mUnbinder.unbind();

        super.onDestroyView();
    }

    @Override
    public boolean onBackPressed() {
        if (mViewModel.hadChanged() && getActivity() != null) {
            new AlertDialog.Builder(getActivity())
                    .setTitle(R.string.account_group_edit_has_changed)
                    .setMessage(R.string.account_group_edit_cancel_changes)
                    .setPositiveButton(R.string.account_group_edit_confirm_cancel,
                            (dialogInterface, what) -> {
                                mViewModel.discartChanges();
                                getActivity().onBackPressed();
                            })
                    .setNegativeButton(R.string.dialog_no, null)
                    .show();
            return false;
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            if (getActivity() != null) {
                getActivity().onBackPressed();
            }
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @BindView(R.id.account_group_name)
    TextInputEditText mGroupName;

    @OnClick(R.id.account_group_add_account)
    void addAccount() {
        List<Integer> ids = new ArrayList<>();
        List<Account> accounts = mViewModel.accounts().getValue();
        if (accounts != null) {
            for (Account account : accounts) {
                ids.add(account.getId());
            }
        }
        mDisposable.add(
                AccountSelectionDialogFragment.select(getFragmentManager(), ids)
                        .subscribe(account -> mViewModel.addAccount(account))
        );
    }

    @OnClick(R.id.account_group_save)
    void save_group() {
        if (StringUtils.isEmpty(mViewModel.name().getValue())) {
            mGroupName.setError(getString(R.string.account_group_edit_name_empty_error));
            return;
        } else {
            mGroupName.setError(null);
        }

        mViewModel.save();

        if (getActivity() != null) {
            getActivity().onBackPressed();
        }
    }

    private void bindView() {
        mViewModel.name().observe(this, text -> {
            String name = mGroupName.getText() != null
                    ? mGroupName.getText().toString()
                    : "";
            if (StringUtils.textChanged(text, name)) {
                mGroupName.setText(text);
            }
        });
        mDisposable.add(
                RxTextView.textChanges(mGroupName)
                        .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                        .distinctUntilChanged()
                        .subscribe(text -> mViewModel.raiseName(text))
        );
    }
}
