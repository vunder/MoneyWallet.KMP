package ru.alexeystarchikov.moneywallet.Dialogs;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.design.widget.TextInputEditText;
import android.support.v4.app.DialogFragment;
import android.support.v4.app.FragmentManager;
import android.view.LayoutInflater;
import android.view.View;

import org.jetbrains.annotations.Contract;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.reactivex.Maybe;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.Utils;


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
            fragment.show(fragmentManager, "ProjectEditDialog");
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

    void setOnProjectDialogListener(OnProjectDialogListener listener) {
        mListener = listener;
    }

    private void raiseProject(Project project) {
        if (mListener != null) {
            mListener.onProjectDialogListener(project);
        }
    }

    @Inject
    MoneyWalletDatabase mDatabase;
    @BindView(R.id.project_name)
    TextInputEditText mNameInput;
    @BindView(R.id.project_description)
    TextInputEditText mDescriptionInput;
    private Unbinder mUnbinder;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
    }

    @NonNull
    @Override
    @SuppressWarnings("InflateParams")
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_project, null, false);

        mUnbinder = ButterKnife.bind(this, view);
        setupDialog();

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setCancelable(false)
                .setOnCancelListener(dialogInterface -> raiseProject(null))
                .setPositiveButton(R.string.dialog_save, null)
                .setNegativeButton(R.string.dialog_cancel, null)
                .setTitle(R.string.project_new_project)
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
    }

    @Nullable
    @Contract(pure = true)
    private Project saveProject() {
        if (Utils.isEmpty(mNameInput.getText().toString())) {
            mNameInput.setError(getString(R.string.project_name_empty_error));
            return null;
        } else {
            mNameInput.setError(null);
        }

        String name = mNameInput.getText().toString();

        Project project = new Project(name, null);
        String description = mDescriptionInput.getText().toString();
        if (!Utils.isEmpty(description)) {
            project.setDescription(description);
        }
        project.setId((int) mDatabase.getProjectDao().add(project));
        return project;
    }

}
