package ru.alexeystarchikov.moneywallet;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.v4.app.DialogFragment;
import android.support.v7.widget.AppCompatCheckBox;
import android.support.v7.widget.AppCompatTextView;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.support.v7.widget.SearchView;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Project;

import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class BudgetProjectSelectionDialogFragment extends DialogFragment {

    private static final String ARG_PROJECTS = BudgetProjectSelectionDialogFragment.class.getName() + ".PROJECTS";

    public static BudgetProjectSelectionDialogFragment newInstance(List<Project> projects) {
        BudgetProjectSelectionDialogFragment fragment = new BudgetProjectSelectionDialogFragment();
        Bundle args = new Bundle();
        if (projects != null && !projects.isEmpty()) {
            String ids[] = new String[projects.size()];
            for (int i = 0; i > projects.size(); ++i) {
                ids[i] = projects.get(i) != null ? Integer.toString(projects.get(i).getId()) : "null";
            }
            args.putString(ARG_PROJECTS, TextUtils.join(",", ids));
        }
        fragment.setArguments(args);
        return fragment;
    }

    public BudgetProjectSelectionDialogFragment() {
    }

    private BudgetProjectSelectionDialogListener mSelectionDialogListener;
    private ProjectAdapter mAdapter;
    private List<Project> mProjects;

    public interface BudgetProjectSelectionDialogListener {
        void onSelected(List<Project> projects);
    }

    public void setOnBudgetProjectSelectionDialogListener(BudgetProjectSelectionDialogListener listener) {
        mSelectionDialogListener = listener;
    }

    private void raiseSelection(List<Project> projects) {
        if (mSelectionDialogListener != null) {
            mSelectionDialogListener.onSelected(projects);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_project_selection, null);
        setupDialog(view, savedInstanceState != null ? savedInstanceState : getArguments());

        return new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .setPositiveButton(R.string.dialog_ok, (dialogInterface, i) -> {
                    List<Project> projects = new ArrayList<>();
                    if (mAdapter.getSelected().contains(null)) {
                        projects.add(null);
                    }
                    for (Project project : mProjects) {
                        if (mAdapter.getSelected().contains(project.getId())) {
                            projects.add(project);
                        }
                    }
                    raiseSelection(projects);
                    dialogInterface.dismiss();
                })
                .setNegativeButton(R.string.dialog_cancel, (dialogInterface, i) -> dialogInterface.cancel())
                .create();
    }

    private void setupDialog(View dialogView, Bundle bundle) {
        RecyclerView recyclerView = dialogView.findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        List<Integer> ids = new ArrayList<>();
        if (bundle.containsKey(ARG_PROJECTS)) {
            String[] stringIds = TextUtils.split(",", bundle.getString(ARG_PROJECTS, ""));
            for (String stringId : stringIds) {
                ids.add(stringId.equals("null") ? null : Integer.parseInt(stringId));
            }
        }
        mAdapter = new ProjectAdapter(ids);
        recyclerView.setAdapter(mAdapter);
        if (getContext() != null) {
            MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getProjectDao()
                    .getAll()
                    .observe(this, projects -> {
                        if (ids.isEmpty() && projects != null) {
                            ids.add(null);
                            for (Project project : projects) {
                                ids.add(project.getId());
                            }
                        }
                        mProjects = projects;
                        mAdapter.setItems(mProjects);
                    });
        }

        SearchView searchView = dialogView.findViewById(R.id.search_view);
        RxObservable.fromView(searchView)
                .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(this::queryProjects);
    }

    private void queryProjects(String searchText) {
        if (getContext() != null) {
            MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getProjectDao()
                    .getAll(searchText)
                    .observe(this, projects -> mAdapter.setItems(projects));
        }
    }

    private interface ProjectListener {
        void onCheckProject(Project project);
        void onUncheckProject(Project project);
    }

    private class ProjectHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private Project mProject;
        private boolean mSelected;
        private TextView mNameTextView;
        private CheckBox mCheckBox;
        private ProjectListener mListener;

        private ProjectHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_selectable_project, parent, false));

            mNameTextView = itemView.findViewById(R.id.project_name);
            mCheckBox = itemView.findViewById(R.id.project_selector);
        }

        public void bind(Project project, boolean selected, ProjectListener listener) {
            mProject = project;
            mSelected = selected;
            mListener = listener;
            mNameTextView.setText(project != null ? project.getFullName() : getString(R.string.budget_projects_empty));
            mNameTextView.setOnClickListener(this);
//            mNameTextView.setOnClickListener(v -> {
//                mSelected = !mSelected;
//                mCheckBox.setChecked(mSelected);
//                itemView.performClick();
//            });
            mCheckBox.setChecked(selected);
            mCheckBox.setOnClickListener(this);
//            mCheckBox.setOnClickListener(v -> {
//                mSelected = mCheckBox.isChecked();
//                itemView.performClick();
//            });
            itemView.setOnClickListener(v -> {
                if (mSelected) {
                    mListener.onCheckProject(mProject);
                } else {
                    mListener.onUncheckProject(mProject);
                }
            });
        }

        void unbind() {
            itemView.setOnClickListener(null);
            mNameTextView.setOnClickListener(null);
            mCheckBox.setOnClickListener(null);
        }

        @Override
        public void onClick(View view) {
            if (view.getClass() == AppCompatTextView.class) {
                mSelected = !mSelected;
                mCheckBox.setChecked(mSelected);
                itemView.performClick();
            } else if (view.getClass() == AppCompatCheckBox.class) {
                mSelected = mCheckBox.isChecked();
                itemView.performClick();
            }
        }
    }

    private class ProjectAdapter extends RecyclerView.Adapter<ProjectHolder> {

        private final List<Project> mProjects = new ArrayList<>();
        private final List<Integer> mSelected;

        ProjectAdapter(List<Integer> selectedIds) {
            mSelected = selectedIds;
        }

        @Override
        public int getItemCount() {
            return mProjects.size();
        }

        @Override
        public void onBindViewHolder(ProjectHolder holder, int position) {
            Project project = mProjects.get(position);
            holder.bind(
                    project,
                    mSelected.contains(project != null ? project.getId() : null),
                    new ProjectListener() {
                        @Override
                        public void onCheckProject(Project project) {
                            Integer value = project != null ? project.getId() : null;
                            if (!mSelected.contains(value))
                                mSelected.add(value);
                        }

                        @Override
                        public void onUncheckProject(Project project) {
                            Integer value = project != null ? project.getId() : null;
                            if (mSelected.contains(value))
                                mSelected.remove(value);
                        }
                    }
            );
        }

        @Override
        public void onViewRecycled(ProjectHolder holder) {
            holder.itemView.setOnClickListener(null);
            holder.unbind();
            super.onViewRecycled(holder);
        }

        @Override
        public ProjectHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new ProjectHolder(layoutInflater, parent);
        }

        void setItems(List<Project> projects) {
            mProjects.clear();
            mProjects.add(null);
            mProjects.addAll(projects);
            notifyDataSetChanged();
        }

        List<Integer> getSelected() {
            return mSelected;
        }
    }

}
