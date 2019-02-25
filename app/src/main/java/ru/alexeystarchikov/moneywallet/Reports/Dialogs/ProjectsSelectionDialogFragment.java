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
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import io.reactivex.Maybe;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;

public class ProjectsSelectionDialogFragment extends DialogFragment {

    public static Maybe select(FragmentManager fragmentManager) {
        return Maybe.create(s -> {
            ProjectsSelectionDialogFragment dialog = new ProjectsSelectionDialogFragment();
            Bundle args = new Bundle();
//            args.putBoolean(ARG_HAS_EMPTY_PROJECT, hasEmptyProject);
//            if (projectIds != null && !projectIds.isEmpty()) {
//                args.putIntegerArrayList(ARG_PROJECT_IDS, projectIds);
//            }
            dialog.setArguments(args);
            dialog.mOkListener = v -> s.onSuccess(new Object());
            dialog.mCancelListener = v -> s.onComplete();
            dialog.show(fragmentManager, "ReportProjectsEditDialog");
        });
    }

    private View.OnClickListener mOkListener;
    private View.OnClickListener mCancelListener;

    @Inject
    MoneyWalletDatabase mDatabase;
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

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .setTitle(R.string.report_settings_projects)
                .setNegativeButton(R.string.dialog_cancel, (di, what) -> mCancelListener.onClick(null))
                .setPositiveButton(R.string.dialog_ok, (di, what) -> mOkListener.onClick(null));

        Bundle args = getArguments();
        if (args != null) {
//            if (args.containsKey(ARG_TITLE)) {
//                builder.setTitle(args.getString(ARG_TITLE));
//            }
        }

        return builder.create();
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
                                        adapter.setItems(list);
                                    }
                                });
                    } else {
                        List<Project> list = new ArrayList<>();
                        list.add(null);
                        adapter.setItems(list);
                    }
                });

        SearchView searchView = view.findViewById(R.id.search_view);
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
            mNameTextView.setText(mProject != null
                    ? mProject.getFullName()
                    : getString(R.string.report_settings_projects_include_empty_project));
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
