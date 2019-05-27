package ru.alexeystarchikov.moneywallet.Dialogs;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import javax.inject.Inject;

import androidx.appcompat.widget.AppCompatCheckBox;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxSearchView;

import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class BudgetProjectSelectionDialogFragment extends DialogFragment {

    private static final String ARG_PROJECTS = BudgetProjectSelectionDialogFragment.class.getName() + ".PROJECTS";

    public static BudgetProjectSelectionDialogFragment newInstance(List<Project> projects) {
        BudgetProjectSelectionDialogFragment fragment = new BudgetProjectSelectionDialogFragment();
        Bundle args = new Bundle();
        if (projects != null && !projects.isEmpty()) {
            String ids[] = new String[projects.size()];
            for (int i = 0; i < projects.size(); ++i) {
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
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();
    @Inject
    MoneyWalletDatabase mDatabase;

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

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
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

    @Override
    public void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    private void setupDialog(View dialogView, Bundle bundle) {
        RecyclerView recyclerView = dialogView.findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        List<Integer> ids = new ArrayList<>();
        if (bundle.containsKey(ARG_PROJECTS)) {
            String[] stringIds = bundle.getString(ARG_PROJECTS, "").split(Pattern.quote(","));
            for (String stringId : stringIds) {
                ids.add(stringId.equals("null") ? null : Integer.parseInt(stringId));
            }
        }
        mAdapter = new ProjectAdapter(ids);
        recyclerView.setAdapter(mAdapter);
        mDatabase
                .getProjectDao()
                .getAll()
                .observe(getViewLifecycleOwner(), projects -> {
                    if (ids.isEmpty() && projects != null) {
                        ids.add(null);
                        for (Project project : projects) {
                            ids.add(project.getId());
                        }
                    }
                    mProjects = projects;
                    mAdapter.setItems(mProjects);
                });

        SearchView searchView = dialogView.findViewById(R.id.search_view);
        mCompositeDisposable.add(
                RxSearchView.queryTextChangeEvents(searchView)
                    .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                    .distinctUntilChanged()
                    .subscribeOn(Schedulers.io())
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(this::queryProjects)
        );
    }

    private void queryProjects(String searchText) {
        mDatabase
                .getProjectDao()
                .getAll(searchText)
                .observe(getViewLifecycleOwner(), projects -> mAdapter.setItems(projects));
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
            mCheckBox.setChecked(selected);
            mCheckBox.setOnClickListener(this);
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
        public void onViewRecycled(@NonNull ProjectHolder holder) {
            holder.itemView.setOnClickListener(null);
            holder.unbind();
            super.onViewRecycled(holder);
        }

        @NonNull
        @Override
        public ProjectHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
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
