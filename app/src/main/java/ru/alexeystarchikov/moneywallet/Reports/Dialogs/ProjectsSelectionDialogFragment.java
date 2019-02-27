package ru.alexeystarchikov.moneywallet.Reports.Dialogs;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;
import androidx.recyclerview.selection.ItemDetailsLookup;
import androidx.recyclerview.selection.SelectionPredicates;
import androidx.recyclerview.selection.SelectionTracker;
import androidx.recyclerview.selection.StableIdKeyProvider;
import androidx.recyclerview.selection.StorageStrategy;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import io.reactivex.Maybe;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;

public class ProjectsSelectionDialogFragment extends DialogFragment {

    public static Maybe<Object> select(FragmentManager fragmentManager) {
        return Maybe.create(s -> {
            ProjectsSelectionDialogFragment dialog = new ProjectsSelectionDialogFragment();
            Bundle args = new Bundle();
            dialog.setArguments(args);
            dialog.mOkListener = v -> {
                ArrayList<Integer> ids = new ArrayList<>();

                Iterator<Long> iterator = dialog.mTracker.getSelection().iterator();
                boolean hasNull = false;
                while (iterator.hasNext()) {
                    long pos = iterator.next();
                    if (pos == 0) {
                        hasNull = true;
                    } else {
                        ids.add(dialog.mItems.get((int) pos).getId());
                    }
                }
                if (ids.size() != (dialog.mItems.size() - 1)) {
                    //Selected some projects
                    int[] ids_array = new int[ids.size()];
                    for (int i = 0; i < ids.size(); ++i) {
                        ids_array[i] = ids.get(i);
                    }
                    dialog.mViewModel.getConfiguration().setProjects(ids_array);
                } else {
                    //Selected all projects
                    dialog.mViewModel.getConfiguration().setProjects(null);
                }

                dialog.mViewModel.getConfiguration().setConsiderEmptyProject(hasNull);
                s.onSuccess(new Object());
            };
            dialog.mCancelListener = v -> s.onComplete();
            dialog.mNoneSelected = none -> {
                Log.d("mNoneSelected", "count=" + dialog.mTracker.getSelection().size());
                Button button = ((AlertDialog) dialog.getDialog()).getButton(AlertDialog.BUTTON_POSITIVE);
                button.setEnabled(!none);
            };
            dialog.show(fragmentManager, "ReportProjectsEditDialog");
        });
    }

    private interface NoneSelected {
        void noneSelected(boolean none);
    }

    private NoneSelected mNoneSelected;

    private View.OnClickListener mOkListener;
    private View.OnClickListener mCancelListener;

    @Inject
    MoneyWalletDatabase mDatabase;
    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    private CustomReportViewModel mViewModel;
    private SelectionTracker<Long> mTracker;
    private List<Project> mItems;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            ReportsViewModel reportsViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory).get(ReportsViewModel.class);
            ReportPresenter presenter = reportsViewModel.getSelectedReport().getValue();
            if (presenter != null) {
                mViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory).get(presenter.ReportType);
                mViewModel.setPresenter(presenter, getActivity());
            }
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_project_selection, null);
        setupDialog(view);

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .setTitle(R.string.report_settings_projects)
                .setNegativeButton(R.string.dialog_cancel, (di, what) -> mCancelListener.onClick(null))
                .setPositiveButton(R.string.dialog_ok, (di, what) -> mOkListener.onClick(null));

        return builder.create();
    }

    @Override
    public void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    private void setupDialog(View view) {
        RecyclerView recyclerView = view.findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        ProjectAdapter adapter = new ProjectAdapter();
        recyclerView.setAdapter(adapter);
        mDatabase.getProjectDao()
                .hasItems()
                .observe(this, has -> {
                    if (has) {
                        mDatabase.getProjectDao()
                                .getAll()
                                .observe(this, list -> {
                                    if (list != null) {
                                        list.add(0, null);
                                        mItems = list;
                                        adapter.setItems(list);

                                        mTracker = new SelectionTracker.Builder<>(
                                                "mySelection",
                                                recyclerView,
                                                new StableIdKeyProvider(recyclerView),
                                                new ProjectDetailsLookup(recyclerView),
                                                StorageStrategy.createLongStorage())
                                                .withSelectionPredicate(SelectionPredicates.createSelectAnything())
                                                .build();
                                        int[] ids = mViewModel.getConfiguration().getProjects();
                                        if (ids != null) {
                                            for (Project project : list) {
                                                if (project != null) {
                                                    int i = 0;
                                                    while (i < ids.length) {
                                                        if (project.getId() == ids[i]) {
                                                            mTracker.select((long) list.indexOf(project));
                                                            break;
                                                        }
                                                        ++i;
                                                    }
                                                }
                                            }
                                        } else {
                                            for (long i = 1; i < list.size(); ++i) {
                                                mTracker.select(i);
                                            }
                                        }
                                        if (mViewModel.getConfiguration().considerEmptyProject()) {
                                            mTracker.select((long) 0);
                                        }
                                        mTracker.addObserver(new SelectionTracker.SelectionObserver() {
                                            @Override
                                            public void onSelectionChanged() {
                                                super.onSelectionChanged();
                                                mNoneSelected.noneSelected(!mTracker.hasSelection());
                                            }
                                        });
                                        adapter.setTracker(mTracker);
                                    }
                                });
                    } else {
                        List<Project> list = new ArrayList<>();
                        list.add(null);
                        adapter.setItems(list);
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

    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
        //super.onCreateOptionsMenu(menu, inflater);
        inflater.inflate(R.menu.menu_report_project_select, menu);
    }

    //    private class ProjectKeyProvider extends ItemKeyProvider<Long> {
//
//        private List<Project> mItems;
//
//        ProjectKeyProvider(List<Project> items) {
//            super(1);
//            mItems = items;
//        }
//
//        @Nullable
//        @Override
//        public Long getKey(int position) {
//            Project project = mItems.get(position);
//            if (project != null) {
//                return (long) project.getId();
//            }
//            return (long) 0;
//        }
//
//        @Override
//        public int getPosition(@NonNull Long key) {
//            if (key == 0) {
//                return mItems.indexOf(null);
//            }
//            int i = 0;
//            while (i < mItems.size()) {
//                Project item = mItems.get(i);
//                if (item != null && item.getId() == key) {
//                    return i;
//                } else {
//                    ++i;
//                }
//            }
//            return -1;
//        }
//    }

    private class ProjectHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private CheckBox mCheckBox;
        private TextView mNameTextView;
        private Project mProject;

        ProjectHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_report_project, parent, false));

            itemView.setOnClickListener(this);
            mCheckBox = itemView.findViewById(R.id.checkBox);
            mNameTextView = itemView.findViewById(R.id.project_name);
        }

        public void bind(Project project, boolean isActivated) {
            mProject = project;
            mNameTextView.setText(mProject != null
                    ? mProject.getFullName()
                    : getString(R.string.report_settings_projects_include_empty_project));
            mCheckBox.setChecked(isActivated);
        }

        @Override
        public void onClick(View view) {
//            setSelectedProject(mProject);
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

                @Override
                public boolean inSelectionHotspot(@NonNull MotionEvent e) {
                    return true;
                }

                @Override
                public boolean inDragRegion(@NonNull MotionEvent e) {
                    return false;
                }
            };
        }

    }

    private class ProjectDetailsLookup extends ItemDetailsLookup<Long> {
        private RecyclerView mRecyclerView;

        ProjectDetailsLookup(RecyclerView recyclerView) {
            mRecyclerView = recyclerView;
        }

        @Nullable
        @Override
        public ItemDetails<Long> getItemDetails(@NonNull MotionEvent e) {
            View view = mRecyclerView.findChildViewUnder(e.getX(), e.getY());
            if (view != null) {
                return ((ProjectHolder) mRecyclerView.getChildViewHolder(view)).getItemDetails();
            }
            return null;
        }
    }

    private class ProjectAdapter extends RecyclerView.Adapter<ProjectHolder> {

        private List<Project> mProjects = new ArrayList<>();
        private SelectionTracker<Long> mTracker;

        ProjectAdapter() {
            setHasStableIds(true);
        }

        void setTracker(SelectionTracker<Long> tracker) {
            mTracker = tracker;
        }

        @Override
        public int getItemCount() {
            return mProjects.size();
        }

        @Override
        public void onBindViewHolder(@NonNull ProjectHolder holder, int position) {
            Project project = mProjects.get(position);

            if (mTracker != null) {
                holder.bind(project, mTracker.isSelected((long) position));
            }
        }

        @NonNull
        @Override
        public ProjectHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new ProjectHolder(layoutInflater, parent);
        }

        void setItems(List<Project> projects) {
            mProjects.clear();
            mProjects.addAll(projects);
            notifyDataSetChanged();
        }

        @Override
        public long getItemId(int position) {
            return position;
//            Project project = mProjects.get(position);
//            return project != null
//                    ? project.getId()
//                    : 0;
        }
    }

}
