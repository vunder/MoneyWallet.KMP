package ru.alexeystarchikov.moneywallet.Reports.Dialogs;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;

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
import androidx.lifecycle.ViewModelProviders;
import androidx.recyclerview.selection.ItemDetailsLookup;
import androidx.recyclerview.selection.SelectionPredicates;
import androidx.recyclerview.selection.SelectionTracker;
import androidx.recyclerview.selection.StableIdKeyProvider;
import androidx.recyclerview.selection.StorageStrategy;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.Maybe;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.ProjectHelper;

public class ProjectsSelectionDialogFragment extends DialogFragment {

    public static Maybe<Object> select(FragmentManager fragmentManager) {
        return Maybe.create(s -> {
            ProjectsSelectionDialogFragment dialog = new ProjectsSelectionDialogFragment();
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
            dialog.show(fragmentManager, "ReportProjectsEditDialog" + new Date().getTime());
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
    private boolean mIncludeEmptyProject;
    private SelectionTracker<Long> mTracker;
    private List<Project> mItems;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();
    private Unbinder mUnbinder;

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
                mIncludeEmptyProject = mViewModel.getConfiguration().considerEmptyProject();
            }
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_report_project_selection, null);
        mUnbinder = ButterKnife.bind(this, view);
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
    public void onDestroyView() {
        mUnbinder.unbind();
        mCompositeDisposable.dispose();
        super.onDestroyView();
    }

    @OnCheckedChanged(R.id.includeEmptyProject)
    void includeEmptyProjectChecked(boolean checked) {
        mIncludeEmptyProject = checked;
        raiseNoneSelected();
    }

    @OnClick({R.id.checkAll, R.id.uncheckAll})
    void checkUncheckAll(Button button) {
        if (mTracker != null) {
            if (button.getId() == R.id.uncheckAll) {
                mTracker.clearSelection();
            } else if (button.getId() == R.id.checkAll) {
                for (int i = 0; i < mItems.size(); ++i) {
                    mTracker.select((long) i);
                }
            }
        }
        raiseNoneSelected();
    }

    private void raiseNoneSelected() {
        if (mNoneSelected != null) {
            mNoneSelected.noneSelected(!mIncludeEmptyProject && (mTracker == null || !mTracker.hasSelection()));
        }
    }

    private void setupDialog(View view) {
        CheckBox checkBox = view.findViewById(R.id.includeEmptyProject);
        checkBox.setChecked(mIncludeEmptyProject);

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
                                            for (long i = 0; i < list.size(); ++i) {
                                                mTracker.select(i);
                                            }
                                        }
                                        mTracker.addObserver(new SelectionTracker.SelectionObserver() {
                                            @Override
                                            public void onSelectionChanged() {
                                                raiseNoneSelected();
                                            }
                                        });
                                        adapter.setTracker(mTracker);
                                    }
                                });
                    } else {
                        List<Project> list = new ArrayList<>();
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
        if (mTracker != null) {
            ArrayList<Integer> ids = new ArrayList<>();

            for (long pos : mTracker.getSelection()) {
                ids.add(mItems.get((int) pos).getId());
            }
            if (ids.size() != mItems.size()) {
                //Selected some projects
                int[] ids_array = new int[ids.size()];
                for (int i = 0; i < ids.size(); ++i) {
                    ids_array[i] = ids.get(i);
                }
                mViewModel.getConfiguration().setProjects(ids_array);
            } else {
                //Selected all projects
                mViewModel.getConfiguration().setProjects(null);
            }
        }

        mViewModel.getConfiguration().setConsiderEmptyProject(mIncludeEmptyProject);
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
//            return mItems.get(position).getId();
//        }
//
//        @Override
//        public int getPosition(@NonNull Long key) {
//            int i = 0;
//            while (i < mItems.size()) {
//                Project item = mItems.get(i);
//                if (item.getId() == key) {
//                    return i;
//                } else {
//                    ++i;
//                }
//            }
//            return -1;
//        }
//    }

    private class ProjectHolder extends RecyclerView.ViewHolder {

        private CheckBox mCheckBox;
        private TextView mNameTextView;

        ProjectHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_report_project, parent, false));

            mCheckBox = itemView.findViewById(R.id.checkBox);
            mNameTextView = itemView.findViewById(R.id.project_name);
        }

        public void bind(Project project, int level, boolean isActivated) {
            mNameTextView.setText(String.format("%s%s", new String(new char[level * 5]).replace('\0', ' '), project.getName()));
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
            MyDiffCallback callback = new MyDiffCallback(projects, mProjects);
            DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(callback);
            diffResult.dispatchUpdatesTo(this);

            mProjects = callback.getProjects();
            // notifyItemRangeChanged(0, mProjects.size());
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

        private class MyDiffCallback extends DiffUtil.Callback {

            private static final int MAX_PARENT_LEVEL = 128;

            List<ProjectItem> oldProjects;
            List<ProjectItem> newProjects;

            MyDiffCallback(List<Project> newProjects, List<ProjectItem> oldItems) {
                List<ProjectItem> newItems = new ArrayList<>();
                Collections.sort(newProjects, (p1, p2) -> {
                    String s1 = !StringUtils.isEmpty(p1.getFullName()) ? p1.getFullName() : ProjectHelper.getFullName(p1, newProjects);
                    String s2 = !StringUtils.isEmpty(p2.getFullName()) ? p2.getFullName() : ProjectHelper.getFullName(p2, newProjects);
                    return s1.compareTo(s2);
                });
                for (int i = 0; i < newProjects.size(); ++i) {
                    if (newProjects.get(i).getParentId() == null) {
                        fillProjects(newProjects.get(i), 0, newProjects, newItems);
                    }
                }
    
                this.newProjects = newItems;
                this.oldProjects = oldItems;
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
    
                public List<ProjectItem> getProjects() {
                return this.newProjects;
            }

            @Override
            public int getOldListSize() {
                return oldProjects != null ? oldProjects.size() : 0;
            }

            @Override
            public int getNewListSize() {
                return newProjects != null ? newProjects.size() : 0;
            }

            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                return oldProjects.get(oldItemPosition).Project.getId() == newProjects.get(newItemPosition).Project.getId();
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                return oldProjects.get(oldItemPosition).Project.getFullName().equals(newProjects.get(newItemPosition).Project.getFullName());
            }

            @Nullable
            @Override
            public Object getChangePayload(int oldItemPosition, int newItemPosition) {
                //you can return particular field for changed item.
                return super.getChangePayload(oldItemPosition, newItemPosition);
            }

        }
    }
}
