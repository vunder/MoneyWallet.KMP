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
import java.util.Collections;
import java.util.Date;
import java.util.List;

import javax.inject.Inject;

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

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.Maybe;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.IntegerUtils;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.ProjectHelper;

public class ProjectsSelectionDialogFragment extends DialogFragment {
    private static final String CAN_HAS_EMPTY_PROJECT = "CAN_HAS_EMPTY_PROJECT";
    private static final int MAX_PARENT_LEVEL = 128;

    public static Maybe<Object> select(FragmentManager fragmentManager, boolean canHasEmptyProject) {
        return Maybe.create(s -> {
            ProjectsSelectionDialogFragment dialog = new ProjectsSelectionDialogFragment();
            Bundle args = new Bundle();
            args.putBoolean(CAN_HAS_EMPTY_PROJECT, canHasEmptyProject);
            dialog.setArguments(args);
            dialog.okListener = v -> {
                dialog.saveState();
                s.onSuccess(new Object());
            };
            dialog.cancelListener = v -> s.onComplete();
            dialog.show(fragmentManager, "ReportProjectsEditDialog" + new Date().getTime());
        });
    }

    private View.OnClickListener okListener;
    private View.OnClickListener cancelListener;

    @Inject
    MoneyWalletDatabase database;
    @Inject
    ViewModelProvider.Factory viewModelFactory;
    private CustomReportViewModel viewModel;
    private boolean canHasEmptyProject;
    private boolean includeEmptyProject;
    private SelectionTracker<Long> tracker;
    private List<Project> items;
    private Unbinder unbinder;
    private boolean ignoreRecursiveSelection;

    @BindView(R.id.includeEmptyProject)
    CheckBox includeEmptyProjectCheckBox;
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
                includeEmptyProject = viewModel.getConfiguration().considerEmptyProject();
            }
        }
        if (getArguments() != null) {
            canHasEmptyProject = getArguments().getBoolean(CAN_HAS_EMPTY_PROJECT, true);
        } else {
            canHasEmptyProject = true;
        }
    }

    @NonNull
    @Override
    @SuppressLint("InflateParams")
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_report_project_selection, null);
        unbinder = ButterKnife.bind(this, view);
        setupDialog();

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .setTitle(R.string.report_settings_projects)
                .setNegativeButton(R.string.dialog_cancel, (di, what) -> cancelListener.onClick(null))
                .setPositiveButton(R.string.dialog_ok, (di, what) -> okListener.onClick(null));

        return builder.create();
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @OnCheckedChanged(R.id.includeEmptyProject)
    void includeEmptyProjectChecked(boolean checked) {
        includeEmptyProject = checked;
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
        boolean none = (!canHasEmptyProject || !includeEmptyProject) && (tracker == null || !tracker.hasSelection());
        if (getDialog() != null) {
            Button button = ((AlertDialog) getDialog()).getButton(AlertDialog.BUTTON_POSITIVE);
            if (button != null) {
                button.setEnabled(!none);
            }
        }
    }

    private void setupDialog() {
        includeEmptyProjectCheckBox.setChecked(includeEmptyProject);
        includeEmptyProjectCheckBox.setVisibility(canHasEmptyProject ? View.VISIBLE : View.GONE);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        ProjectAdapter adapter = new ProjectAdapter();
        recyclerView.setAdapter(adapter);

        if (database.getProjectDao().hasItems()) {
            List<Project> list = database.getProjectDao().all();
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

//                                        @Override
//                                        public boolean inSelectionHotspot(@NonNull MotionEvent e) {
//                                            return selectionMode;
//                                        }
//
//                                        @Override
//                                        public boolean inDragRegion(@NonNull MotionEvent e) {
//                                            return false;
//                                        }
                                        };
                                    }
                                }
                                return null;
                            }
                        },
                        StorageStrategy.createLongStorage()
                )
                        .build();
                int[] ids = viewModel.getConfiguration().getProjects();
                if (ids != null) {
                    for (Project project : list) {
                        if (project != null) {
                            int i = 0;
                            while (i < ids.length) {
                                if (project.getId() == ids[i]) {
                                    tracker.select((long) list.indexOf(project));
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
                    public void onItemStateChanged(@NonNull Object key, boolean selected) {
                        if (ignoreRecursiveSelection)
                            return;

                        ignoreRecursiveSelection = true;

                        List<Long> ids = new ArrayList<>();
                        List<Project> queue = new ArrayList<>();
                        queue.add(items.get(((Long) key).intValue()));
                        while (!queue.isEmpty()) {
                            Project project = queue.get(0);
                            queue.remove(0);
                            for (int i = 0; i < items.size(); ++i) {
                                if (!IntegerUtils.valueChanged(items.get(i).getParentId(), project.getId())) {
                                    queue.add(items.get(i));
                                    ids.add((long) i);
                                }
                            }
                        }
                        if (!ids.isEmpty())
                            tracker.setItemsSelected(ids, selected);

                        ignoreRecursiveSelection = false;
                    }

                    @Override
                    public void onSelectionChanged() {
                        raiseNoneSelected();
                    }
                });
                adapter.setTracker(tracker);
            }
        } else {
            List<Project> list = new ArrayList<>();
            adapter.setItems(list);
            raiseNoneSelected();
        }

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
                //Selected some projects
                int[] ids_array = new int[ids.size()];
                for (int i = 0; i < ids.size(); ++i) {
                    ids_array[i] = ids.get(i);
                }
                viewModel.getConfiguration().setProjects(ids_array);
            } else {
                //Selected all projects
                viewModel.getConfiguration().setProjects(null);
            }
        }

        if (canHasEmptyProject) {
            viewModel.getConfiguration().setConsiderEmptyProject(includeEmptyProject);
        }
    }

    private class ProjectHolder extends RecyclerView.ViewHolder implements CompoundButton.OnCheckedChangeListener {

        private CheckBox mCheckBox;

        ProjectHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_report_project, parent, false));

            mCheckBox = itemView.findViewById(R.id.checkBox);
            mCheckBox.setOnCheckedChangeListener(this);
        }

        public void bind(Project project, int level, boolean isActivated) {
            mCheckBox.setText(String.format("%s%s", new String(new char[level * 5]).replace('\0', ' '), project.getName()));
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

    private class ProjectAdapter extends RecyclerView.Adapter<ProjectHolder> {

        private List<ProjectItem> mProjects = new ArrayList<>();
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
            ProjectItem project = mProjects.get(position);

            if (mTracker != null) {
                holder.bind(project.Project, project.Level, mTracker.isSelected((long) position));
            }
        }

        @NonNull
        @Override
        public ProjectHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new ProjectHolder(layoutInflater, parent);
        }

        void setItems(List<Project> projects) {
            List<ProjectItem> newItems = new ArrayList<>();
            Collections.sort(projects, (p1, p2) -> {
                String s1 = !StringUtils.isEmpty(p1.getFullName()) ? p1.getFullName() : ProjectHelper.getFullName(p1, projects);
                String s2 = !StringUtils.isEmpty(p2.getFullName()) ? p2.getFullName() : ProjectHelper.getFullName(p2, projects);
                return s1.compareTo(s2);
            });
            for (int i = 0; i < projects.size(); ++i) {
                if (projects.get(i).getParentId() == null) {
                    fillProjects(projects.get(i), 0, projects, newItems);
                }
            }
            mProjects = newItems;
            notifyDataSetChanged();
        }

        private void fillProjects(Project item, int level, List<Project> projects, List<ProjectItem> results) {
            if (level > MAX_PARENT_LEVEL) {
                return;
            }
            results.add(new ProjectItem(item, level));
            for (Project subItem : projects) {
                if (subItem.getParentId() != null && subItem.getParentId().equals(item.getId())) {
                    fillProjects(subItem, level + 1, projects, results);
                }
            }
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        public class ProjectItem {
            public Project Project;
            int Level;

            private ProjectItem(Project project, int level) {
                this.Project = project;
                this.Level = level;
            }
        }
    }
}
