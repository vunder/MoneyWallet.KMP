package ru.alexeystarchikov.moneywallet;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.DialogFragment;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.support.v7.widget.SearchView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Project;

/**
 * Created by alexe on 18.11.2017.
 */

public class ProjectSelectionDialogFragment extends DialogFragment {

    private static final String ARG_PROJECT_ID = ProjectSelectionDialogFragment.class.getName() + ".PROJECT_ID";

    private ProjectSelectionDialogFragment.ProjectSelectionDialogListener mProjectSelectionDialogListener;
    private RecyclerView mProjectRecyclerView;
    private SearchView mSearchView;
    private ProjectSelectionDialogFragment.ProjectAdapter mAdapter;

    public interface ProjectSelectionDialogListener {
        void onProjectSelected(Project project);
    }

    public void setOnProjectSelectionDialogListener(ProjectSelectionDialogFragment.ProjectSelectionDialogListener listener) {
        mProjectSelectionDialogListener = listener;
    }

    public ProjectSelectionDialogFragment() {
    }

    public static ProjectSelectionDialogFragment newInstance(@Nullable Project project) {
        return newInstance(project.getId());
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

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_project_selection, null);
        setupDialog(view, savedInstanceState != null ? savedInstanceState : getArguments());

        return new AlertDialog.Builder(getActivity())
                .setCancelable(true)
                .setView(view)
                .create();
    }

    private void setupDialog(View dialogView, Bundle bundle) {
        mProjectRecyclerView = dialogView.findViewById(R.id.recycler_view);
        mProjectRecyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));
        mAdapter = new ProjectSelectionDialogFragment.ProjectAdapter();
        mProjectRecyclerView.setAdapter(mAdapter);
        MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getProjectDao()
                .getAll()
                .observe(getActivity(), list -> {
                    mAdapter.setItems(list);
                    if (getArguments().containsKey(ARG_PROJECT_ID)) {
                        int id = getArguments().getInt(ARG_PROJECT_ID);
                        for (int i = 0; i < list.size(); ++i) {
                            if (list.get(i).getId() == id) {
                                mProjectRecyclerView.scrollToPosition(i);
                                break;
                            }
                        }
                    }
                });
        mSearchView = dialogView.findViewById(R.id.search_view);
        mSearchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                queryProjects(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                queryProjects(newText);
                return true;
            }

            private void queryProjects(String searchText) {
                MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getProjectDao()
                        .getAll("%" + searchText + "%")
                        .observe(getActivity(), list -> {
                            mAdapter.setItems(list);
                            if (getArguments().containsKey(ARG_PROJECT_ID)) {
                                int id = getArguments().getInt(ARG_PROJECT_ID);
                                for (int i = 0; i < list.size(); ++i) {
                                    if (list.get(i).getId() == id) {
                                        mProjectRecyclerView.scrollToPosition(i);
                                        break;
                                    }
                                }
                            }
                        });
            }
        });
    }

    private void setSelectedProject(Project project) {
        if (mProjectSelectionDialogListener != null) {
            mProjectSelectionDialogListener.onProjectSelected(project);
            dismiss();
        }
    }

    private class ProjectHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private TextView mNameTextView;
        protected Project mProject;

        public ProjectHolder(LayoutInflater inflater, ViewGroup parent) {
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

        public ProjectAdapter() {
        }

        @Override
        public int getItemCount() {
            return mProjects.size();
        }

        @Override
        public void onBindViewHolder(ProjectSelectionDialogFragment.ProjectHolder holder, int position) {
            Project project = mProjects.get(position);
            holder.bind(project);
        }

        @Override
        public ProjectSelectionDialogFragment.ProjectHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getActivity());
            return new ProjectSelectionDialogFragment.ProjectHolder(layoutInflater, parent);
        }

        public void setItems(List<Project> projects) {
            mProjects.clear();
            mProjects.addAll(projects);
            notifyDataSetChanged();
        }
    }

}
