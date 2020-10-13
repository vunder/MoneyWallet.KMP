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
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.brandongogetap.stickyheaders.StickyLayoutManager;
import com.brandongogetap.stickyheaders.exposed.StickyHeader;
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dialogs.ReceiverDialogFragment;
import ru.alexeystarchikov.moneywallet.models.Receiver;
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
        ReceiversAdapter adapter = new ReceiversAdapter();
        StickyLayoutManager layoutManager = new StickyLayoutManager(getContext(), adapter);
        layoutManager.elevateHeaders(true);
        recyclerView.setLayoutManager(layoutManager);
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
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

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
                    ReceiverItem receiverItem = (ReceiverItem) adapter.items.get(position);
                    switch (item.getItemId()) {
                        case R.id.receiver_item_menu_edit:
                            mCompositeDisposable.add(ReceiverDialogFragment.edit(getParentFragmentManager(), receiverItem.receiver.getId()).subscribe(o -> {
                            }));
                            return true;
                        case R.id.receiver_item_menu_delete:
                            if (getContext() != null) {
                                new AlertDialog.Builder(getContext())
                                        .setTitle(R.string.receiver_delete_title)
                                        .setMessage(getString(R.string.receiver_delete_message, receiverItem.receiver.getName()))
                                        .setNegativeButton(R.string.dialog_no, null)
                                        .setPositiveButton(R.string.receiver_delete_button_yes, (dialogInterface, what) -> viewModel.delete(receiverItem.receiver))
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

    private static class Holder extends RecyclerView.ViewHolder {
        public Holder(@NonNull View itemView) {
            super(itemView);
        }

        public void bind(CustomItem item) {
        }
    }

    private class ReceiverHolder extends Holder implements View.OnCreateContextMenuListener {
        private TextView nameTextView;
        Receiver receiver;

        ReceiverHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_receiver, parent, false));

            itemView.setOnCreateContextMenuListener(this);
            nameTextView = itemView.findViewById(R.id.receiver_name);
        }

        @Override
        public void bind(CustomItem item) {
            receiver = ((ReceiverItem) item).receiver;
            nameTextView.setText(item.title);
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view, ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (getActivity() != null) {
                MenuInflater inflater = getActivity().getMenuInflater();
                inflater.inflate(R.menu.context_menu_receiver_item, contextMenu);
            }
        }
    }

    private static class ReceiverHeaderHolder extends Holder {
        private TextView nameTextView;

        ReceiverHeaderHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_receiver_header, parent, false));

            nameTextView = itemView.findViewById(R.id.receiver_name);
        }

        @Override
        public void bind(CustomItem item) {
            nameTextView.setText(item.title);
        }
    }

    private static class CustomItem {
        String title;
        boolean IsHeader;
    }

    private static class ReceiverItem extends CustomItem {
        Receiver receiver;

        ReceiverItem(Receiver receiver) {
            this.receiver = receiver;
            this.title = receiver.getName();
            this.IsHeader = false;
        }
    }

    private static class ReceiverHeaderItem extends CustomItem implements StickyHeader {
        ReceiverHeaderItem(String title) {
            this.title = title;
            this.IsHeader = true;
        }
    }

    private class ReceiversAdapter extends RecyclerView.Adapter<Holder> implements StickyHeaderHandler {
        private List<CustomItem> items = new ArrayList<>();
        private int mPosition;

        public int getPosition() {
            return mPosition;
        }

        public void setPosition(int value) {
            mPosition = value;
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            CustomItem item = items.get(position);
            holder.bind(item);
            if (item.IsHeader) {
                holder.itemView.setOnLongClickListener(null);
            } else {
                holder.itemView.setOnLongClickListener(v -> {
                    setPosition(holder.getBindingAdapterPosition());
                    return false;
                });
            }
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return viewType == 0
                    ? new ReceiverHolder(layoutInflater, parent)
                    : new ReceiverHeaderHolder(layoutInflater, parent);
        }

        @Override
        public int getItemViewType(int position) {
            CustomItem item = items.get(position);
            return item.IsHeader
                    ? 1
                    : 0;
        }

        void setItems(List<Receiver> receivers) {
            List<CustomItem> newItems = new ArrayList<>();
            String title = null;
            for (Receiver receiver : receivers) {
                String tmpTitle = getTitle(receiver.getName());
                if (StringUtils.textChanged(title, tmpTitle)) {
                    title = tmpTitle;
                    newItems.add(new ReceiverHeaderItem(title));
                }
                newItems.add(new ReceiverItem(receiver));
            }

            DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new MyDiffCallback(newItems, items));
            items = newItems;
            diffResult.dispatchUpdatesTo(this);
        }

        @Override
        public List<?> getAdapterData() {
            return items;
        }

        private String getTitle(String name) {
            char letter = name.trim().substring(0, 1).toUpperCase().charAt(0);
            if (Character.isLetter(letter))
                return String.valueOf(letter);
            return "#";
        }

        private class MyDiffCallback extends DiffUtil.Callback {
            List<CustomItem> oldItems;
            List<CustomItem> newItems;

            MyDiffCallback(List<CustomItem> newItems, List<CustomItem> oldItems) {
                this.newItems = newItems;
                this.oldItems = oldItems;
            }

            @Override
            public int getOldListSize() {
                return oldItems != null ? oldItems.size() : 0;
            }

            @Override
            public int getNewListSize() {
                return newItems != null ? newItems.size() : 0;
            }

            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                CustomItem oldItem = oldItems.get(oldItemPosition);
                CustomItem newItem = newItems.get(newItemPosition);
                return oldItem == newItem;
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                CustomItem oldItem = oldItems.get(oldItemPosition);
                CustomItem newItem = newItems.get(newItemPosition);
                return oldItem.IsHeader == newItem.IsHeader && !StringUtils.textChanged(oldItem.title, newItem.title);
            }
        }
    }

}
