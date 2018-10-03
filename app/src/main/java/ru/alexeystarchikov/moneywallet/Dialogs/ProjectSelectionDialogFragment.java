package ru.alexeystarchikov.moneywallet.Dialogs;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import io.reactivex.Observable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxSearchView;

import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class ProjectSelectionDialogFragment extends DialogFragment {

    private static final String ARG_PROJECT_ID = ProjectSelectionDialogFragment.class.getName() + ".PROJECT_ID";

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
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext().getApplicationContext());
            mDatabase
                    .getProjectDao()
                    .getAll()
                    .observe(this, list -> {
                        mAdapter.setItems(list);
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
                    .switchMap(searchText -> Observable.<List<Project>>create(source -> {
                        source.onNext(mDatabase.getProjectDao().getAllx(searchText));
                        source.onComplete();
//                            mDatabase
//                                    .getProjectDao()
//                                    .getAll(searchText)
//                                    .observe(this, projects -> {
//                                        source.onNext(projects);
//                                        source.onComplete();
//                                    });
                    }))
                    .subscribeOn(Schedulers.io())
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(projects -> mAdapter.setItems(projects));
            if (preferences.getBoolean("activate_project_search", false)) {
                searchView.setIconified(false);
            }
        }
        Toolbar toolbar = dialogView.findViewById(R.id.toolbar);
        toolbar.inflateMenu(R.menu.menu_project_selection);
        MenuItem addMenuItem = toolbar.getMenu().findItem(R.id.project_add);
        addMenuItem.setOnMenuItemClickListener(menuItem -> {
            ProjectDialogFragment.edit(getFragmentManager(), 0).subscribe(project -> {
                if (project != null) {
                    setSelectedProject(project);
                }
            });
            return true;
        });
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

        public void bind(Project project) {
            mProject = project;
            mNameTextView.setText(mProject.getFullName());
        }

        @Override
        public void onClick(View view) {
            setSelectedProject(mProject);
        }

    }

    private class ProjectAdapter extends RecyclerView.Adapter<ProjectSelectionDialogFragment.ProjectHolder> {

        private List<Project> mProjects = new ArrayList<>();

        ProjectAdapter() {
        }

        @Override
        public int getItemCount() {
            return mProjects.size();
        }

        @Override
        public void onBindViewHolder(@NonNull ProjectSelectionDialogFragment.ProjectHolder holder, int position) {
            Project project = mProjects.get(position);
            holder.bind(project);
        }

        @NonNull
        @Override
        public ProjectSelectionDialogFragment.ProjectHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new ProjectSelectionDialogFragment.ProjectHolder(layoutInflater, parent);
        }

        void setItems(List<Project> projects) {
            mProjects.clear();
            mProjects.addAll(projects);
            notifyDataSetChanged();
        }
    }

}
