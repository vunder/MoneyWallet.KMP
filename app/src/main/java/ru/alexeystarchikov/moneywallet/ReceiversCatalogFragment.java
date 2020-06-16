package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dialogs.ReceiverDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.ViewModels.ReceiversViewModel;

public class ReceiversCatalogFragment extends Fragment {

    public static ReceiversCatalogFragment newInstance() {
        ReceiversCatalogFragment fragment = new ReceiversCatalogFragment();
        Bundle args = new Bundle();
//        args.putInt(ARG_ACCOUNT_ID, accountId);
        fragment.setArguments(args);
        return fragment;
    }

    public ReceiversCatalogFragment() {
        // Required empty public constructor
    }

    @Inject
    ViewModelProvider.Factory viewModelFactory;
    @BindView(R.id.receiver_recycler_view)
    RecyclerView recyclerView;
    @BindView(R.id.receivers_add_receiver)
    FloatingActionButton fab;
    private ReceiversViewModel viewModel;
    private Unbinder unbinder;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            viewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(ReceiversViewModel.class);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_catalogs_receivers, container, false);

        unbinder = ButterKnife.bind(this, view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        ReceiversAdapter adapter = new ReceiversAdapter();
        recyclerView.setAdapter(adapter);
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE)
                    fab.show();
                super.onScrollStateChanged(recyclerView, newState);
            }

            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0 || dy < 0 && fab.isShown())
                    fab.hide();
            }
        });

        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        ReceiversAdapter adapter = (ReceiversAdapter) recyclerView.getAdapter();
        if (adapter != null) {
            viewModel.receivers().observe(getViewLifecycleOwner(), adapter::setItems);
        }
    }

    @Override
    public void onDestroyView() {
        if (unbinder != null) {
            unbinder.unbind();
        }
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    @Override
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        int position;
        ReceiversAdapter adapter = (ReceiversAdapter) recyclerView.getAdapter();
        if (adapter != null) {
            try {
                position = adapter.getPosition();
                if (position >= 0) {
                    Receiver receiver = adapter.mReceivers.get(position);
                    switch (item.getItemId()) {
                        case R.id.receiver_item_menu_edit:
                            mCompositeDisposable.add(ReceiverDialogFragment.edit(getParentFragmentManager(), receiver.getId()).subscribe(o -> {
                            }));
                            return true;
                        case R.id.receiver_item_menu_delete:
                            if (getContext() != null) {
                                new AlertDialog.Builder(getContext())
                                        .setTitle(R.string.receiver_delete_title)
                                        .setMessage(getString(R.string.receiver_delete_message, receiver.getName()))
                                        .setNegativeButton(R.string.dialog_no, null)
                                        .setPositiveButton(R.string.receiver_delete_button_yes, (dialogInterface, what) -> viewModel.delete(receiver))
                                        .setCancelable(true)
                                        .show();
                            }
                            return true;
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return super.onContextItemSelected(item);
    }

    @OnClick(R.id.receivers_add_receiver)
    void addReceiver() {
        mCompositeDisposable.add(ReceiverDialogFragment.edit(getParentFragmentManager(), 0).subscribe(o -> {
        }));
    }

    private class ReceiverHolder extends RecyclerView.ViewHolder
            implements View.OnCreateContextMenuListener {

        private TextView mNameTextView;
        Receiver mReceiver;

        ReceiverHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_receiver, parent, false));

            itemView.setOnCreateContextMenuListener(this);
            mNameTextView = itemView.findViewById(R.id.receiver_name);
        }

        public void bind(Receiver receiver) {
            mReceiver = receiver;
            mNameTextView.setText(mReceiver.getName());
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view, ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (getActivity() != null) {
                MenuInflater inflater = getActivity().getMenuInflater();
                inflater.inflate(R.menu.context_menu_receiver_item, contextMenu);
            }
        }
    }

    private class ReceiversAdapter extends RecyclerView.Adapter<ReceiverHolder> {
        private List<Receiver> mReceivers = new ArrayList<>();
        private int mPosition;

        public int getPosition() {
            return mPosition;
        }

        public void setPosition(int value) {
            mPosition = value;
        }

        @Override
        public int getItemCount() {
            return mReceivers.size();
        }

        @Override
        public void onBindViewHolder(@NonNull ReceiverHolder holder, int position) {
            Receiver receiver = mReceivers.get(position);
            holder.bind(receiver);
            holder.itemView.setOnLongClickListener(v -> {
                setPosition(holder.getBindingAdapterPosition());
                return false;
            });
        }

        @NonNull
        @Override
        public ReceiverHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new ReceiverHolder(layoutInflater, parent);
        }

        void setItems(List<Receiver> receivers) {
//            DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new MyDiffCallback(receivers, mReceivers));
//            diffResult.dispatchUpdatesTo(this);
            mReceivers = receivers;
            notifyDataSetChanged();
        }

//        private class MyDiffCallback extends DiffUtil.Callback {
//
//            List<Receiver> mOldTransactions;
//            List<Receiver> mNewTransactions;
//
//            MyDiffCallback(List<Receiver> newPersons, List<Receiver> oldPersons) {
//                this.mNewTransactions = newPersons;
//                this.mOldTransactions = oldPersons;
//            }
//
//            @Override
//            public int getOldListSize() {
//                return mOldTransactions != null ? mOldTransactions.size() : 0;
//            }
//
//            @Override
//            public int getNewListSize() {
//                return mNewTransactions != null ? mNewTransactions.size() : 0;
//            }
//
//            @Override
//            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
//                return mOldTransactions.get(oldItemPosition).getId() == mNewTransactions.get(newItemPosition).getId();
//            }
//
//            @Override
//            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
//                return mOldTransactions.get(oldItemPosition).getName()
//                        .equals(mNewTransactions.get(newItemPosition).getName());
//            }
//
//            @Nullable
//            @Override
//            public Object getChangePayload(int oldItemPosition, int newItemPosition) {
//                //you can return particular field for changed item.
//                return super.getChangePayload(oldItemPosition, newItemPosition);
//            }
//
//        }
    }

}
