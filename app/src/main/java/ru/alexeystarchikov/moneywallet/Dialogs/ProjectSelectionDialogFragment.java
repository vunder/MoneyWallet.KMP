package ru.alexeystarchikov.moneywallet.Dialogs;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxMenuItem;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxSearchView;
import ru.alexeystarchikov.moneywallet.StringUtils;

import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class ProjectSelectionDialogFragment extends DialogFragment {

    private static final String TAG = ProjectSelectionDialogFragment.class.getSimpleName();

    private static final String ARG_PROJECT_ID = ProjectSelectionDialogFragment.class.getName() + ".PROJECT_ID";
    private static final int MAX_PARENT_LEVEL = 128;

    private ProjectSelectionDialogFragment.ProjectSelectionDialogListener mProjectSelectionDialogListener;
    private RecyclerView mProjectRecyclerView;
    private ProjectSelectionDialogFragment.ProjectAdapter mAdapter;
    @Inject
    MoneyWalletDatabase mDatabase;

    public interface ProjectSelectionDialogListener {
        void onProjectSelected(Project project);
    }

    public void setOnProjectSelectionDialogListener(ProjectSelectionDialogFragment.ProjectSelectionDialogListener listener) {
        mProjectSelectionDialogListener = listener;
    }

    public ProjectSelectionDialogFragment() {
    }

    public static ProjectSelectionDialogFragment newInstance(@Nullable Project project) {
        return newInstance(project != null ? project.getId() : null);
    }

    public static ProjectSelectionDialogFragment newInstance(Integer projectId) {
        ProjectSelectionDialogFragment fragment = new ProjectSelectionDialogFragment();
        Bundle args = new Bundle();
        if (projectId != null && projectId > 0) {
            args.putInt(ARG_PROJECT_ID, projectId);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
    }

    @NonNull
    @Override
    @SuppressLint("InflateParams")
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_project_selection, null);
        setupDialog(view);

        return new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .create();
    }

    private Disposable mDisposable;

    private void setupDialog(View dialogView) {
        mProjectRecyclerView = dialogView.findViewById(R.id.recycler_view);
        mProjectRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        mAdapter = new ProjectSelectionDialogFragment.ProjectAdapter();
        mProjectRecyclerView.setAdapter(mAdapter);
        if (getContext() != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            mDatabase
                    .getProjectDao()
                    .getAll()
                    .observe(this, list -> {
                        mAdapter.setItems(list, "");
                        if (list != null) {
                            int projectId = 0;
                            if (getArguments() != null && getArguments().containsKey(ARG_PROJECT_ID)) {
                                projectId = getArguments().getInt(ARG_PROJECT_ID, 0);
                            } else if (preferences.contains("last_used_project_id")) {
                                projectId = preferences.getInt("last_used_project_id", 0);
                            }
                            if (projectId > 0) {
                                for (int i = 0; i < list.size(); ++i) {
                                    if (list.get(i).getId() == projectId) {
                                        mProjectRecyclerView.scrollToPosition(i);
                                        break;
                                    }
                                }
                            }
                        }
                    });
            SearchView searchView = dialogView.findViewById(R.id.search_view);
            mDisposable = RxSearchView.queryTextChangeEvents(searchView)
                    .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                    .distinctUntilChanged()
                    .subscribeOn(Schedulers.io())
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(this::queryProjects);
            if (preferences.getBoolean("activate_project_search", false)) {
                searchView.setIconified(false);
            }
        }
        Toolbar toolbar = dialogView.findViewById(R.id.toolbar);
        toolbar.inflateMenu(R.menu.menu_project_selection);
        MenuItem addMenuItem = toolbar.getMenu().findItem(R.id.project_add);
        RxMenuItem.menuClickEvents(addMenuItem)
                .flatMap(x -> ProjectDialogFragment.edit(getFragmentManager(), 0).toObservable())
                .filter(x -> x != null)
                .doOnNext(this::setSelectedProject)
                .subscribe();
    }

    private void queryProjects(String searchText) {
        mDatabase
                .getProjectDao()
                .getAll()
                .observe(this, list -> mAdapter.setItems(list, searchText));
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mDisposable.dispose();
    }

    private void setSelectedProject(Project project) {
        if (mProjectSelectionDialogListener != null) {
            if (project != null) {
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
                preferences.edit()
                        .putInt("last_used_project_id", project.getId())
                        .apply();
            }
            mProjectSelectionDialogListener.onProjectSelected(project);
            dismiss();
        }
    }

    private class ProjectHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private TextView mNameTextView;
        Project mProject;

        ProjectHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_simple_project, parent, false));

            itemView.setOnClickListener(this);
            mNameTextView = itemView.findViewById(R.id.project_name);
        }

        public void bind(Project project, int level) {
            mProject = project;
            mNameTextView.setText(String.format("%s%s", new String(new char[level * 5]).replace('\0', ' '), mProject.getName()));
        }

        @Override
        public void onClick(View view) {
            setSelectedProject(mProject);
        }

    }

    class ProjectItem {
        public Project Project;
        List<Project> Subprojects;
        int Level;

        private ProjectItem(Project project, int level, List<Project> subs) {
            this.Project = project;
            this.Subprojects = subs;
            this.Level = level;
        }

    }

    private class ProjectAdapter extends RecyclerView.Adapter<ProjectSelectionDialogFragment.ProjectHolder> {

        private List<ProjectItem> mProjects = new ArrayList<>();

        ProjectAdapter() {
        }

        @Override
        public int getItemCount() {
            return mProjects.size();
        }

        @Override
        public void onBindViewHolder(@NonNull ProjectSelectionDialogFragment.ProjectHolder holder, int position) {
            ProjectItem projectItem = mProjects.get(position);
            holder.bind(projectItem.Project, projectItem.Level);
        }

        @NonNull
        @Override
        public ProjectSelectionDialogFragment.ProjectHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new ProjectSelectionDialogFragment.ProjectHolder(layoutInflater, parent);
        }

        void setItems(List<Project> projects, String filter) {
            mProjects.clear();

            Collections.sort(projects, (p1, p2) -> {
                String s1 = !StringUtils.isEmpty(p1.getFullName()) ? p1.getFullName() : getFullName(p1, projects);
                String s2 = !StringUtils.isEmpty(p2.getFullName()) ? p2.getFullName() : getFullName(p2, projects);
                return s1.compareTo(s2);
            });
            List<ProjectItem> result = new ArrayList<>();
            for (int i = 0; i < projects.size(); ++i) {
                if (projects.get(i).getParentId() == null) {
                    fillProjects(result, projects.get(i), 0, projects);
                }
            }
            int index = 0;
            if (!filter.isEmpty()) {
                filter = filter.toLowerCase();
            }
            for (int i = 0; i < result.size(); ++i) {
                Project item = result.get(i).Project;
                boolean has = hasFilter(filter, item.getName().toLowerCase());
                if (!has) {
                    List<Project> subs = result.get(i).Subprojects;
                    for (int j = 0; j < subs.size(); ++j) {
                        Project subitem = subs.get(j);
                        has = subitem != null && subitem.getParentId() != null && subitem.getParentId().equals(item.getId()) && hasFilter(filter, subitem.getName().toLowerCase());
                        if (has) {
                            break;
                        }
                    }
                }
                if (has) {
                    mProjects.add(index++, result.get(i));
                }
            }


            notifyDataSetChanged();
        }

        private String getFullName(Project project, List<Project> projects) {
            StringBuilder builder = new StringBuilder(100);
            int level = 0;
            while (project != null) {
                builder.insert(0, project.getName());
                if (level > MAX_PARENT_LEVEL) {
                    Log.e(TAG, "Reached maximum level for project id=" + project.getId() + " fullname=" + project.getFullName());
                    break;
                }
                if (project.getParentId() != null) {
                    builder.insert(0, ":");
                    ++level;
                    for (int i = 0; i < projects.size(); ++i) {
                        if (projects.get(i).getId() == project.getParentId()) {
                            project = projects.get(i);
                            break;
                        }
                    }
                } else {
                    project = null;
                }
            }
            return builder.toString();
        }

        private boolean hasFilter(String pattern, String name) {
            String[] filters = pattern.split(" ");
            if (filters.length > 2) {
                for (String filter : filters) {
                    if (name.contains(filter)) {
                        return true;
                    }
                }
            } else if (filters.length > 0) {
                return name.contains(filters[0]);
            }
            return false;
        }

        private void fillProjects(List<ProjectItem> result, Project item, int level, List<Project> projects) {
            if (level > MAX_PARENT_LEVEL) {
                return;
            }
            List<Project> subs = new ArrayList<>();
            result.add(new ProjectItem(item, level, subs));
            for (Project subItem : projects) {
                if (subItem.getParentId() != null && subItem.getParentId().equals(item.getId())) {
                    subs.add(subItem);
                    fillProjects(result, subItem, level + 1, projects);
                }
            }
        }
    }

}
