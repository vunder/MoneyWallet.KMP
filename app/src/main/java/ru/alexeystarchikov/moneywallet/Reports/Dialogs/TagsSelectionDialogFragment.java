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
import butterknife.OnCheckedChanged;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.Maybe;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Tag;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;

public class TagsSelectionDialogFragment extends DialogFragment {
    public static Maybe<Object> select(FragmentManager fragmentManager) {
        return Maybe.create(s -> {
            TagsSelectionDialogFragment dialog = new TagsSelectionDialogFragment();
            Bundle args = new Bundle();
            dialog.setArguments(args);
            dialog.okListener = v -> {
                dialog.saveState();
                s.onSuccess(new Object());
            };
            dialog.cancelListener = v -> s.onComplete();
            dialog.show(fragmentManager, "ReportTagsEditDialog" + new Date().getTime());
        });
    }

    private View.OnClickListener okListener;
    private View.OnClickListener cancelListener;

    @Inject
    MoneyWalletDatabase database;
    @Inject
    ViewModelProvider.Factory viewModelFactory;
    private CustomReportViewModel viewModel;
    private boolean withoutTags;
    private SelectionTracker<Long> tracker;
    private List<Tag> items;
    private Unbinder unbinder;

    @BindView(R.id.without_tags)
    CheckBox withoutTagsCheckBox;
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
                withoutTags = viewModel.getConfiguration().withoutTags();
            }
        }
    }

    @NonNull
    @Override
    @SuppressLint("InflateParams")
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_report_tag_selection, null);
        unbinder = ButterKnife.bind(this, view);
        setupDialog();

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .setTitle(R.string.report_settings_tags)
                .setNegativeButton(R.string.dialog_cancel, (di, what) -> cancelListener.onClick(null))
                .setPositiveButton(R.string.dialog_ok, (di, what) -> okListener.onClick(null));

        return builder.create();
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @OnCheckedChanged(R.id.without_tags)
    void withoutTagsChecked(boolean checked) {
        withoutTags = checked;
        raiseNoneSelected();
    }

    @OnClick({R.id.checkAll, R.id.uncheckAll})
    void checkUncheckAll(Button button) {
        if (tracker != null) {
            if (button.getId() == R.id.uncheckAll) {
                tracker.clearSelection();
            } else if (button.getId() == R.id.checkAll) {
                List<Long> ids = new ArrayList<>(items.size());
                for (int i = 0; i < items.size(); ++i) {
                    ids.add((long) i);
                }
                tracker.setItemsSelected(ids, true);
            }
        }
    }

    private void raiseNoneSelected() {
        boolean none = tracker == null || !tracker.hasSelection();
        if (getDialog() != null) {
            Button button = ((AlertDialog) getDialog()).getButton(AlertDialog.BUTTON_POSITIVE);
            if (button != null) {
                button.setEnabled(!none);
            }
        }
    }

    private void setupDialog() {
        withoutTagsCheckBox.setChecked(withoutTags);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        TagAdapter adapter = new TagAdapter();
        recyclerView.setAdapter(adapter);

        if (database.getTagDao().hasItems()) {
            List<Tag> list = database.getTagDao().all();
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
                                                return vh.getAdapterPosition();
                                            }

                                            @Override
                                            public Long getSelectionKey() {
                                                return (long) vh.getAdapterPosition();
                                            }
                                        };
                                    }
                                }
                                return null;
                            }
                        },
                        StorageStrategy.createLongStorage()
                )
                        .build();
                int[] ids = viewModel.getConfiguration().getTags();
                if (ids != null) {
                    for (Tag tag : list) {
                        if (tag != null) {
                            int i = 0;
                            while (i < ids.length) {
                                if (tag.getId() == ids[i]) {
                                    tracker.select((long) list.indexOf(tag));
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
        } else {
            List<Tag> list = new ArrayList<>();
            adapter.setItems(list);
            raiseNoneSelected();
        }
    }

    private void saveState() {
        if (tracker != null) {
            ArrayList<Integer> ids = new ArrayList<>();

            for (long pos : tracker.getSelection()) {
                ids.add(items.get((int) pos).getId());
            }
            if (ids.size() != items.size()) {
                //Selected some tags
                int[] ids_array = new int[ids.size()];
                for (int i = 0; i < ids.size(); ++i) {
                    ids_array[i] = ids.get(i);
                }
                viewModel.getConfiguration().setTags(ids_array);
            } else {
                //Selected all tags
                viewModel.getConfiguration().setTags(null);
            }
        }

        viewModel.getConfiguration().setWithoutTags(withoutTags);
    }

    private class TagHolder extends RecyclerView.ViewHolder implements CompoundButton.OnCheckedChangeListener {

        private CheckBox mCheckBox;

        TagHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_report_project, parent, false));

            mCheckBox = itemView.findViewById(R.id.checkBox);
            mCheckBox.setOnCheckedChangeListener(this);
        }

        public void bind(Tag tag, boolean isActivated) {
            mCheckBox.setText(tag.getName());
            mCheckBox.setChecked(isActivated);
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

    private class TagAdapter extends RecyclerView.Adapter<TagHolder> {
        private List<Tag> tags = new ArrayList<>();
        private SelectionTracker<Long> mTracker;

        TagAdapter() {
            setHasStableIds(true);
        }

        void setTracker(SelectionTracker<Long> tracker) {
            mTracker = tracker;
        }

        @Override
        public int getItemCount() {
            return tags.size();
        }

        @Override
        public void onBindViewHolder(@NonNull TagHolder holder, int position) {
            Tag tag = tags.get(position);

            if (mTracker != null) {
                holder.bind(tag, mTracker.isSelected((long) position));
            }
        }

        @NonNull
        @Override
        public TagHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new TagHolder(layoutInflater, parent);
        }

        void setItems(List<Tag> tags) {
            this.tags.clear();
            this.tags.addAll(tags);
            notifyDataSetChanged();
        }

        @Override
        public long getItemId(int position) {
            if (position < 0 || position >= this.getItemCount())
                return -1;
            Tag tag = tags.get(position);
            return tag != null ? tag.getId() : -1;
        }
    }
}

