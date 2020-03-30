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
    RecyclerView mRecyclerView;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            ReportsViewModel reportsViewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(ReportsViewModel.class);
            ReportPresenter presenter = reportsViewModel.getSelectedReport().getValue();
            if (presenter != null) {
                viewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(presenter.ReportType);
                viewModel.setPresenter(presenter, getActivity());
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

        return builder.create();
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
                for (int i = 0; i < items.size(); ++i) {
                    tracker.select((long) i);
                }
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
        RecyclerView recyclerView = view.findViewById(R.id.recycler_view);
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
                                new AccountDetailsLookup(recyclerView),
                                StorageStrategy.createLongStorage())
                                .build();
                        int[] ids = viewModel.getConfiguration().getAccounts();
                        if (ids != null) {
                            for (Account account : list) {
                                if (account != null) {
                                    int i = 0;
                                    while (i < ids.length) {
                                        if (account.getId() == ids[i]) {
                                            tracker.select((long) list.indexOf(account));
                                            break;
                                        }
                                        ++i;
                                    }
                                }
                            }
                        } else {
                            for (long i = 0; i < list.size(); ++i) {
                                tracker.select(i);
                            }
                        }
                        tracker.addObserver(new SelectionTracker.SelectionObserver() {
                            @Override
                            public void onSelectionChanged() {
                                raiseNoneSelected();
                            }
                        });
                        adapter.setTracker(tracker);
                    }
                });

//        SearchView searchView = view.findViewById(R.id.search_view);
//        mCompositeDisposable.add(RxSearchView.queryTextChangeEvents(searchView)
//                .debounce(Settings.SEARCH_DELAY, TimeUnit.MILLISECONDS)
//                .distinctUntilChanged()
//                .subscribeOn(Schedulers.io())
//                .observeOn(AndroidSchedulers.mainThread())
//                .subscribe());
    }

    private void saveState() {
        if (tracker != null) {
            ArrayList<Integer> ids = new ArrayList<>();
            for (long pos : tracker.getSelection()) {
                ids.add(items.get((int) pos).getId());
            }
            if (ids.size() != items.size()) {
                //Selected some accounts
                int[] ids_array = new int[ids.size()];
                for (int i = 0; i < ids.size(); ++i) {
                    ids_array[i] = ids.get(i);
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

        AccountHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_report_receiver, parent, false));

            mCheckBox = itemView.findViewById(R.id.checkBox);
            mCheckBox.setOnCheckedChangeListener(this);
        }

        public void bind(Account account, boolean isActivated) {
            mCheckBox.setText(account.getName());
            mCheckBox.setChecked(isActivated);
        }

        ItemDetailsLookup.ItemDetails<Long> getItemDetails() {
            return new ItemDetailsLookup.ItemDetails<Long>() {
                @Override
                public int getPosition() {
                    return getAdapterPosition();
                }

                @Override
                public Long getSelectionKey() {
                    return (long) getAdapterPosition();
                }

//                @Override
//                public boolean inSelectionHotspot(@NonNull MotionEvent e) {
//                    return true;
//                }
//
//                @Override
//                public boolean inDragRegion(@NonNull MotionEvent e) {
//                    return false;
//                }
            };
        }

        @Override
        public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
            long key = getAdapterPosition();
            if (isChecked)
                tracker.select(key);
            else
                tracker.deselect(key);
            raiseNoneSelected();
        }
    }

    private static class AccountDetailsLookup extends ItemDetailsLookup<Long> {
        private RecyclerView mRecyclerView;

        AccountDetailsLookup(RecyclerView recyclerView) {
            mRecyclerView = recyclerView;
        }

        @Nullable
        @Override
        public ItemDetails<Long> getItemDetails(@NonNull MotionEvent e) {
            View view = mRecyclerView.findChildViewUnder(e.getX(), e.getY());
            if (view != null) {
                return ((AccountHolder) mRecyclerView.getChildViewHolder(view)).getItemDetails();
            }
            return null;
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
                holder.bind(account, tracker.isSelected((long) position));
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
            return position;
        }
    }
}
