package ru.alexeystarchikov.moneywallet.Reports.Dialogs;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;
import androidx.recyclerview.widget.RecyclerView;
import io.reactivex.Observable;
import io.reactivex.Single;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;

public class ProjectsSelectionDialogFragment extends DialogFragment {

    private static final String ARG_PROJECT_IDS = ProjectsSelectionDialogFragment.class.getName() + ".PROJECTS";
    private static final String ARG_HAS_EMPTY_PROJECT = ProjectsSelectionDialogFragment.class.getName() + ".HAS_EMPTY_PROJECT";

    public static Single<Project[]> select(FragmentManager fragmentManager, boolean hasEmptyProject, ArrayList<Integer> projectIds) {
        return Single.create(s -> {
            ProjectsSelectionDialogFragment dialog = new ProjectsSelectionDialogFragment();
            Bundle args = new Bundle();
            args.putBoolean(ARG_HAS_EMPTY_PROJECT, hasEmptyProject);
            if (projectIds != null && !projectIds.isEmpty()) {
                args.putIntegerArrayList(ARG_PROJECT_IDS, projectIds);
            }
            dialog.setArguments(args);
            dialog.show(fragmentManager, "ReportProjectsEditDialog");
        });
    }

    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    private CustomReportViewModel mViewModel;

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

        return new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .create();
    }

    private void setupDialog(View view) {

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
//            setSelectedProject(mProject);
        }

    }

    private class ProjectAdapter extends RecyclerView.Adapter<ProjectHolder> {

        private List<Project> mProjects = new ArrayList<>();

        ProjectAdapter() {
        }

        @Override
        public int getItemCount() {
            return mProjects.size();
        }

        @Override
        public void onBindViewHolder(@NonNull ProjectHolder holder, int position) {
            Project project = mProjects.get(position);
            holder.bind(project);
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
    }

}
