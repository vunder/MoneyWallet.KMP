package ru.alexeystarchikov.moneywallet.Dialogs;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.jetbrains.annotations.Contract;

import javax.inject.Inject;

import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;

import java.util.Date;
import java.util.List;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnItemSelected;
import butterknife.Unbinder;
import io.reactivex.Maybe;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.ViewModels.ProjectsViewModel;
import ru.alexeystarchikov.moneywallet.helpers.ProjectHelper;


public class ProjectDialogFragment extends DialogFragment {

    private static final String ARG_PROJECT_ID = ProjectDialogFragment.class.getName() + ".PROJECT_ID";

    public static Maybe<Project> edit(FragmentManager fragmentManager, int projectId) {
        return Maybe.create(source -> {
            ProjectDialogFragment fragment = new ProjectDialogFragment();
            Bundle args = new Bundle();
            if (projectId > 0) {
                args.putInt(ARG_PROJECT_ID, projectId);
            }
            fragment.setArguments(args);
            fragment.show(fragmentManager, "ProjectEditDialog" + new Date().getTime());
            fragment.setOnProjectDialogListener(project -> {
                if (project != null) {
                    source.onSuccess(project);
                } else {
                    source.onComplete();
                }
            });
        });
    }

    private interface OnProjectDialogListener {
        void onProjectDialogListener(Project project);
    }

    private OnProjectDialogListener mListener;

    private void setOnProjectDialogListener(OnProjectDialogListener listener) {
        mListener = listener;
    }

    private void raiseProject(Project project) {
        if (mListener != null) {
            mListener.onProjectDialogListener(project);
        }
    }

    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    @Inject
    MoneyWalletDatabase mDatabase;
    @BindView(R.id.project_name)
    TextInputEditText mNameInput;
    @BindView(R.id.project_description)
    TextInputEditText mDescriptionInput;
    @BindView(R.id.project_parent_project)
    Spinner mProjectsSpinner;
    @BindView(R.id.project_parent_project_layout)
    TextInputLayout mParentProjectLayout;
    private Unbinder mUnbinder;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();
    private int mId;
    private ProjectsViewModel mViewModel;

    @OnItemSelected(R.id.project_parent_project)
    void parentProjectSelected() {
        mParentProjectLayout.setError(null);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            mViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory).get(ProjectsViewModel.class);
        }
    }

    @NonNull
    @Override
    @SuppressWarnings("InflateParams")
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_project, null, false);

        mUnbinder = ButterKnife.bind(this, view);

        if (getArguments() != null) {
            mId = getArguments().getInt(ARG_PROJECT_ID, 0);
            if (mId > 0) {
                Project project = mDatabase.getProjectDao().get(mId);
                mNameInput.setText(project.getName());
                mDescriptionInput.setText(project.getDescription());
            }
        }
        setupDialog();

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setCancelable(false)
                .setOnCancelListener(dialogInterface -> raiseProject(null))
                .setPositiveButton(R.string.dialog_save, null)
                .setNegativeButton(R.string.dialog_cancel, null)
                .setTitle(mId > 0 ? R.string.project_edit_project : R.string.project_new_project)
                .setView(view)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> {
                raiseProject(null);
                dialogInterface.dismiss();
            });
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                Project project = saveProject();
                if (project != null) {
                    raiseProject(project);
                    dialogInterface.dismiss();
                }
            });
        });
        dialog.setCanceledOnTouchOutside(false);

        return dialog;
    }

    @Override
    public void onDestroyView() {
        mUnbinder.unbind();

        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    private void setupDialog() {
        mCompositeDisposable.add(
                RxTextView.textChanges(mNameInput).subscribe(text -> mNameInput.setError(null))
        );

        mViewModel.projectsTree().removeObservers(this);
        mViewModel.projectsTree().observe(this, projects -> {
            if (projects != null && getContext() != null) {
                projects.add(0, null);
                ProjectAdapter adapter = new ProjectAdapter(getActivity(), R.layout.list_item_simple_project, R.id.project_name, projects);
                mProjectsSpinner.setAdapter(adapter);
                mProjectsSpinner.setSelected(false);
                if (mId > 0) {
                    Project project = mDatabase.getProjectDao().get(mId);
                    if (project != null && project.getParentId() != null) {
                        project = project.getParentId() != null
                                ? mDatabase.getProjectDao().get(project.getParentId())
                                : null;
                        mProjectsSpinner.setSelection(projects.indexOf(project));
                    }
                }
            }
        });
    }

    @Nullable
    @Contract(pure = true)
    private Project saveProject() {
        String name = mNameInput.getText() != null
                ? mNameInput.getText().toString()
                : "";
        if (StringUtils.isEmpty(name)) {
            mNameInput.setError(getString(R.string.project_name_empty_error));
            return null;
        } else {
            mNameInput.setError(null);
        }

        String description = mDescriptionInput.getText() != null
                ? mDescriptionInput.getText().toString()
                : "";
        Project parentProject = (Project) mProjectsSpinner.getSelectedItem();
        if (parentProject != null && parentProject.getId() == mId) {
            mParentProjectLayout.setError(getString(R.string.project_same_subproject_error));
            return null;
        } else {
            mParentProjectLayout.setError(null);
        }

        Project project;

        if (mId > 0) {
            project = mDatabase.getProjectDao().get(mId);
        } else {
            project = new Project(name, parentProject);
        }
        project.setName(name);
        if (parentProject != null) {
            List<Project> allProjects = mDatabase.getProjectDao().all();
            project.setFullName(ProjectHelper.getFullName(project, allProjects));
            project.setParentId(parentProject.getId());
        } else {
            project.setFullName(name);
            project.setParentId(null);
        }
        if (!StringUtils.isEmpty(description)) {
            project.setDescription(description);
        } else {
            project.setDescription(null);
        }

        if (mId > 0) {
            mDatabase.getProjectDao().update(project);
        } else {
            project.setId((int) mDatabase.getProjectDao().add(project));
        }
        return project;
    }

    private class ProjectAdapter extends ArrayAdapter<Project> {
        ProjectAdapter(Activity context, int resourceId, int textViewId, List<Project> list) {
            super(context, resourceId, textViewId, list);
            mInflater = context.getLayoutInflater();
        }

        private LayoutInflater mInflater;

        @NonNull
        @Override
        public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
            return getRowView(position, convertView, parent, true);
        }

        @Override
        public View getDropDownView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
            return getRowView(position, convertView, parent, false);
        }

        private View getRowView(int position, View convertView, ViewGroup parent, boolean fullName) {
            Holder holder;
            if (convertView == null) {
                convertView = mInflater.inflate(R.layout.list_item_simple_project_with_margins, parent, false);
                holder = new Holder();
                holder.nameTextView = convertView.findViewById(R.id.project_name);
                convertView.setTag(holder);
            } else {
                holder = (Holder) convertView.getTag();
            }
            Project project = getItem(position);
            if (project != null) {
                if (fullName) {
                    holder.nameTextView.setText(project.getFullName());
                } else {
                    holder.nameTextView.setText(project.getName());
                }
            } else {
                holder.nameTextView.setText(R.string.EmptyText);
            }
            return convertView;
        }

        private class Holder {
            TextView nameTextView;
        }
    }
}
