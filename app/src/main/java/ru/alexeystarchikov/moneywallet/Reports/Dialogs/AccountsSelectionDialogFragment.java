package ru.alexeystarchikov.moneywallet.Reports.Dialogs;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.selection.ItemDetailsLookup;
import androidx.recyclerview.selection.SelectionTracker;
import androidx.recyclerview.selection.StorageStrategy;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.Maybe;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class AccountsSelectionDialogFragment extends DialogFragment {
    public static Maybe<Object> select(FragmentManager fragmentManager) {
        return Maybe.create(s -> {
            AccountsSelectionDialogFragment dialog = new AccountsSelectionDialogFragment();
            Bundle args = new Bundle();
            dialog.setArguments(args);
            dialog.mOkListener = v -> {
                dialog.saveState();
                s.onSuccess(new Object());
            };
            dialog.mCancelListener = v -> s.onComplete();
            dialog.mNoneSelected = none -> {
                if (dialog.getDialog() != null) {
                    Button button = ((AlertDialog) dialog.getDialog()).getButton(AlertDialog.BUTTON_POSITIVE);
                    if (button != null) {
                        button.setEnabled(!none);
                    }
                }
            };
            dialog.show(fragmentManager, AccountsSelectionDialogFragment.class.getSimpleName() + new Date().getTime());
        });
    }

    private interface NoneSelected {
        void noneSelected(boolean none);
    }

    private NoneSelected mNoneSelected;
    private View.OnClickListener mOkListener;
    private View.OnClickListener mCancelListener;

    @Inject
    MoneyWalletDatabase database;
    @Inject
    ViewModelProvider.Factory viewModelFactory;

    private CustomReportViewModel viewModel;
    private SelectionTracker<Long> tracker;
    private List<Account> items;
    private CompositeDisposable compositeDisposable = new CompositeDisposable();
    private Unbinder unbinder;

    @BindView(R.id.recycler_view)
    RecyclerView recyclerView;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            ReportsViewModel reportsViewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(ReportsViewModel.class);
            ReportPresenter presenter = reportsViewModel.getSelectedReport().getValue();
            if (presenter != null) {
                viewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(presenter.ReportType);
                boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getActivity()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
                viewModel.setPresenter(presenter, getActivity(), preserveDecimals);
            }
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        @SuppressLint("InflateParams") View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_report_account_selection, null, false);
        unbinder = ButterKnife.bind(this, view);
        setupDialog(view);

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .setTitle(R.string.report_settings_accounts)
                .setNegativeButton(R.string.dialog_cancel, (di, what) -> mCancelListener.onClick(null))
                .setPositiveButton(R.string.dialog_ok, (di, what) -> mOkListener.onClick(null));

        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(di -> raiseNoneSelected());

        return dialog;
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        compositeDisposable.dispose();
        super.onDestroyView();
    }

    @OnClick({R.id.checkAll, R.id.uncheckAll})
    void checkUncheckAll(Button button) {
        if (tracker != null) {
            if (button.getId() == R.id.uncheckAll) {
                tracker.clearSelection();
            } else if (button.getId() == R.id.checkAll) {
                List<Long> ids = new ArrayList<>(items.size());
                for (Account account : items) {
                    ids.add((long) account.getId());
                }
                tracker.setItemsSelected(ids, true);
            }
        }
        raiseNoneSelected();
    }

    private void raiseNoneSelected() {
        if (mNoneSelected != null) {
            mNoneSelected.noneSelected(tracker == null || !tracker.hasSelection());
        }
    }

    private void setupDialog(View view) {
        recyclerView = view.findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        AccountAdapter adapter = new AccountAdapter();
        recyclerView.setAdapter(adapter);
        database.getAccountDao()
                .getAll()
                .observe(this, list -> {
                    if (list != null) {
                        items = list;
                        adapter.setItems(list);

                        tracker = new SelectionTracker.Builder<>(
                                "mySelection",
                                recyclerView,
                                new MyStableIdKeyProvider(recyclerView),
                                new ItemDetailsLookup<Long>() {
                                    @Nullable
                                    @Override
                                    public ItemDetails<Long> getItemDetails(@NonNull MotionEvent e) {
                                        View view = recyclerView.findChildViewUnder(e.getX(), e.getY());
                                        if (view != null) {
                                            RecyclerView.ViewHolder vh = recyclerView.getChildViewHolder(view);
                                            if (vh != null) {
                                                return new ItemDetailsLookup.ItemDetails<Long>() {
                                                    @Override
                                                    public int getPosition() {
                                                        return vh.getBindingAdapterPosition();
                                                    }

                                                    @Override
                                                    public Long getSelectionKey() {
                                                        return vh.getItemId();
                                                    }
                                                };
                                            }
                                        }
                                        return null;
                                    }
                                },
                                StorageStrategy.createLongStorage())
                                .build();
                        int[] ids = viewModel.getConfiguration().getAccounts();
                        if (ids != null) {
                            for (int id : ids) {
                                tracker.select((long) id);
                            }
                        } else {
                            for (int i = 0; i < list.size(); ++i) {
                                tracker.select((long) list.get(i).getId());
                            }
                        }
                        tracker.addObserver(new SelectionTracker.SelectionObserver<Long>() {
                            @Override
                            public void onSelectionChanged() {
                                raiseNoneSelected();
                            }
                        });
                        adapter.setTracker(tracker);
                        raiseNoneSelected();
                    }
                });
    }

    private void saveState() {
        if (tracker != null) {
            if (tracker.getSelection().size() != items.size()) {
                //Selected some accounts
                int[] ids_array = new int[tracker.getSelection().size()];
                int i = 0;
                for (long id : tracker.getSelection()) {
                    ids_array[i++] = (int) id;
                }
                viewModel.getConfiguration().setAccounts(ids_array);
            } else {
                //Selected all accounts
                viewModel.getConfiguration().setAccounts(null);
            }
        }
    }

    private class AccountHolder extends RecyclerView.ViewHolder implements CompoundButton.OnCheckedChangeListener {
        private CheckBox mCheckBox;
        private Account account;

        AccountHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_report_receiver, parent, false));

            mCheckBox = itemView.findViewById(R.id.checkBox);
            mCheckBox.setOnCheckedChangeListener(this);
        }

        public void bind(Account account, boolean isActivated) {
            this.account = account;
            mCheckBox.setText(account.getName());
            mCheckBox.setChecked(isActivated);
        }

        @Override
        public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
            long key = account.getId();
            if (isChecked)
                tracker.select(key);
            else
                tracker.deselect(key);
            raiseNoneSelected();
        }
    }

    private class AccountAdapter extends RecyclerView.Adapter<AccountHolder> {

        private List<Account> accounts = new ArrayList<>();
        private SelectionTracker<Long> tracker;

        AccountAdapter() {
            setHasStableIds(true);
        }

        void setTracker(SelectionTracker<Long> tracker) {
            this.tracker = tracker;
        }

        @Override
        public int getItemCount() {
            return accounts.size();
        }

        @Override
        public void onBindViewHolder(@NonNull AccountHolder holder, int position) {
            Account account = accounts.get(position);

            if (tracker != null) {
                holder.bind(account, tracker.isSelected((long) account.getId()));
            }
        }

        @NonNull
        @Override
        public AccountHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new AccountHolder(layoutInflater, parent);
        }

        void setItems(List<Account> accounts) {
            this.accounts.clear();
            this.accounts.addAll(accounts);
            notifyDataSetChanged();
        }

        @Override
        public long getItemId(int position) {
            if (position < 0 || position >= this.getItemCount())
                return -1;
            Account account = accounts.get(position);
            return account != null ? account.getId() : -1;
        }
    }
}
