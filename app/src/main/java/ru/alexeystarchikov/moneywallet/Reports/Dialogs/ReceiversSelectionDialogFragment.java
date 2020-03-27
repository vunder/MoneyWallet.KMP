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

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.selection.ItemDetailsLookup;
import androidx.recyclerview.selection.SelectionPredicates;
import androidx.recyclerview.selection.SelectionTracker;
import androidx.recyclerview.selection.StorageStrategy;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.Maybe;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;

public class ReceiversSelectionDialogFragment extends DialogFragment {
    private static final String CAN_HAS_EMPTY_RECEIVER = "CAN_HAS_EMPTY_RECEIVER";

    public static Maybe<Object> select(FragmentManager fragmentManager, boolean canHasEmptyReceiver) {
        return Maybe.create(s -> {
            ReceiversSelectionDialogFragment dialog = new ReceiversSelectionDialogFragment();
            Bundle args = new Bundle();
            args.putBoolean(CAN_HAS_EMPTY_RECEIVER, canHasEmptyReceiver);
            dialog.setArguments(args);
            dialog.okListener = v -> {
                dialog.saveState();
                s.onSuccess(new Object());
            };
            dialog.cancelListener = v -> s.onComplete();
            dialog.noneSelected = none -> {
                if (dialog.getDialog() != null) {
                    Button button = ((AlertDialog) dialog.getDialog()).getButton(AlertDialog.BUTTON_POSITIVE);
                    if (button != null) {
                        button.setEnabled(!none);
                    }
                }
            };
            dialog.show(fragmentManager, "ReportReceiversEditDialog");
        });
    }

    private interface NoneSelected {
        void noneSelected(boolean none);
    }

    private NoneSelected noneSelected;

    private View.OnClickListener okListener;
    private View.OnClickListener cancelListener;

    @Inject
    MoneyWalletDatabase database;
    @Inject
    ViewModelProvider.Factory viewModelFactory;

    private CustomReportViewModel viewModel;
    private boolean canHasEmptyReceiver;
    private boolean includeEmptyReceiver;
    private SelectionTracker<Long> tracker;
    private List<Receiver> items;
    private CompositeDisposable compositeDisposable = new CompositeDisposable();
    private Unbinder unbinder;

    @BindView(R.id.includeEmptyReceiver)
    CheckBox includeEmptyReceiverCheckBox;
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
                viewModel.setPresenter(presenter, getActivity());
                includeEmptyReceiver = viewModel.getConfiguration().considerEmptyReceiver();
            }
        }
        if (getArguments() != null) {
            canHasEmptyReceiver = getArguments().getBoolean(CAN_HAS_EMPTY_RECEIVER, true);
        } else {
            canHasEmptyReceiver = true;
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        @SuppressLint("InflateParams") View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_report_receiver_selection, null, false);
        unbinder = ButterKnife.bind(this, view);
        setupDialog();

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .setTitle(R.string.report_settings_receivers)
                .setNegativeButton(R.string.dialog_cancel, (di, what) -> cancelListener.onClick(null))
                .setPositiveButton(R.string.dialog_ok, (di, what) -> okListener.onClick(null));

        return builder.create();
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        compositeDisposable.dispose();
        super.onDestroyView();
    }

    @OnCheckedChanged(R.id.includeEmptyReceiver)
    void includeEmptyReceiverChecked(boolean checked) {
        includeEmptyReceiver = checked;
        raiseNoneSelected();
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
        if (noneSelected != null) {
            noneSelected.noneSelected((!canHasEmptyReceiver || !includeEmptyReceiver) && (tracker == null || !tracker.hasSelection()));
        }
    }

    private void setupDialog() {
        includeEmptyReceiverCheckBox.setChecked(includeEmptyReceiver);
        includeEmptyReceiverCheckBox.setVisibility(canHasEmptyReceiver ? View.VISIBLE : View.GONE);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        ReceiverAdapter adapter = new ReceiverAdapter();
        recyclerView.setAdapter(adapter);

        database.getReceiverDao()
                .hasItems()
                .observe(this, has -> {
                    if (has) {
                        database.getReceiverDao()
                                .getAll()
                                .observe(this, list -> {
                                    if (list != null) {
                                        items = list;
                                        adapter.setItems(list);

                                        tracker = new SelectionTracker.Builder<>(
                                                "mySelection",
                                                recyclerView,
                                                new MyStableIdKeyProvider(recyclerView),
                                                new ReceiverDetailsLookup(recyclerView),
                                                StorageStrategy.createLongStorage()
                                        )
                                                .build();
                                        int[] ids = viewModel.getConfiguration().getReceivers();
                                        if (ids != null) {
                                            for (Receiver receiver : list) {
                                                if (receiver != null) {
                                                    int i = 0;
                                                    while (i < ids.length) {
                                                        if (receiver.getId() == ids[i]) {
                                                            tracker.select((long) list.indexOf(receiver));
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
                    } else {
                        List<Receiver> list = new ArrayList<>();
                        adapter.setItems(list);
                        raiseNoneSelected();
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
                //Selected some receivers
                int[] ids_array = new int[ids.size()];
                for (int i = 0; i < ids.size(); ++i) {
                    ids_array[i] = ids.get(i);
                }
                viewModel.getConfiguration().setReceivers(ids_array);
            } else {
                //Selected all receivers
                viewModel.getConfiguration().setReceivers(null);
            }
        }

        if (canHasEmptyReceiver) {
            viewModel.getConfiguration().setConsiderEmptyReceiver(includeEmptyReceiver);
        }
    }

    //    private class ReceiverKeyProvider extends ItemKeyProvider<Long> {
//
//        private List<Receiver> mItems;
//
//        ReceiverKeyProvider(List<Receiver> items) {
//            super(1);
//            mItems = items;
//        }
//
//        @Nullable
//        @Override
//        public Long getKey(int position) {
//            return mItems.get(position).getId();
//        }
//
//        @Override
//        public int getPosition(@NonNull Long key) {
//            int i = 0;
//            while (i < mItems.size()) {
//                Receiver item = mItems.get(i);
//                if (item.getId() == key) {
//                    return i;
//                } else {
//                    ++i;
//                }
//            }
//            return -1;
//        }
//    }

    private class ReceiverHolder extends RecyclerView.ViewHolder implements CompoundButton.OnCheckedChangeListener {

        private CheckBox mCheckBox;

        ReceiverHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_report_receiver, parent, false));

            mCheckBox = itemView.findViewById(R.id.checkBox);
            mCheckBox.setOnCheckedChangeListener(this);
        }

        public void bind(Receiver receiver, boolean isActivated) {
            mCheckBox.setText(receiver.getName());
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
        }
    }

    private static class ReceiverDetailsLookup extends ItemDetailsLookup<Long> {
        private RecyclerView mRecyclerView;

        ReceiverDetailsLookup(RecyclerView recyclerView) {
            mRecyclerView = recyclerView;
        }

        @Nullable
        @Override
        public ItemDetails<Long> getItemDetails(@NonNull MotionEvent e) {
            View view = mRecyclerView.findChildViewUnder(e.getX(), e.getY());
            if (view != null) {
                return ((ReceiverHolder) mRecyclerView.getChildViewHolder(view)).getItemDetails();
            }
            return null;
        }
    }

    private class ReceiverAdapter extends RecyclerView.Adapter<ReceiverHolder> {

        private List<Receiver> mReceivers = new ArrayList<>();
        private SelectionTracker<Long> mTracker;

        ReceiverAdapter() {
            setHasStableIds(true);
        }

        void setTracker(SelectionTracker<Long> tracker) {
            mTracker = tracker;
        }

        @Override
        public int getItemCount() {
            return mReceivers.size();
        }

        @Override
        public void onBindViewHolder(@NonNull ReceiverHolder holder, int position) {
            Receiver receiver = mReceivers.get(position);

            if (mTracker != null) {
                holder.bind(receiver, mTracker.isSelected((long) position));
            }
        }

        @NonNull
        @Override
        public ReceiverHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new ReceiverHolder(layoutInflater, parent);
        }

        void setItems(List<Receiver> receivers) {
            mReceivers.clear();
            mReceivers.addAll(receivers);
            notifyDataSetChanged();
        }

        @Override
        public long getItemId(int position) {
            return position;
        }
    }
}
