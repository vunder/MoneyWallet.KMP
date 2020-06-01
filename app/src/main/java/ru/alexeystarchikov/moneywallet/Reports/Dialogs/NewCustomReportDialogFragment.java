package ru.alexeystarchikov.moneywallet.Reports.Dialogs;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import com.google.android.material.textfield.TextInputEditText;

import java.util.Date;
import java.util.UUID;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.reactivex.Maybe;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class NewCustomReportDialogFragment extends DialogFragment {
    public static Maybe<ReportPresenter> createCustomReport(FragmentManager fragmentManager) {
        return Maybe.create(s -> {
            NewCustomReportDialogFragment dialog = new NewCustomReportDialogFragment();
            Bundle args = new Bundle();
            dialog.setArguments(args);
            dialog.okListener = v -> {
                if (dialog.reportNameEditText.getText() != null && dialog.reportDescriptionEditText.getText() != null) {
                    ReportPresenter currentPresenter = dialog.viewModel.getPresenter();
                    ReportPresenter presenter = new ReportPresenter(
                            currentPresenter.ReportType,
                            dialog.reportNameEditText.getText().toString(),
                            dialog.reportDescriptionEditText.getText().toString(),
                            UUID.randomUUID().toString()
                    );
                    s.onSuccess(presenter);
                } else {
                    s.onComplete();
                }
            };
            dialog.cancelListener = v -> s.onComplete();
            dialog.show(fragmentManager, NewCustomReportDialogFragment.class.getSimpleName() + new Date().getTime());
        });
    }

    private View.OnClickListener okListener;
    private View.OnClickListener cancelListener;

    @Inject
    ViewModelProvider.Factory viewModelFactory;

    @BindView(R.id.report_name)
    TextInputEditText reportNameEditText;
    @BindView(R.id.report_description)
    TextInputEditText reportDescriptionEditText;

    private CustomReportViewModel viewModel;
    private Unbinder unbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            ReportsViewModel reportsViewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(ReportsViewModel.class);
            ReportPresenter presenter = reportsViewModel.getSelectedReport().getValue();
            if (presenter != null) {
                viewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(presenter.ReportType);
                boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getActivity()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
                viewModel.setPresenter(presenter, getActivity(), preserveDecimals);
            }
        }
    }

    @NonNull
    @Override
    @SuppressLint("InflateParams")
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_report_new_custom_report, null);
        unbinder = ButterKnife.bind(this, view);

        setupDialog();

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setView(view)
                .setTitle(R.string.report_settings_save_new_report)
                .setNegativeButton(R.string.dialog_cancel, (di, what) -> cancelListener.onClick(null))
                .setPositiveButton(R.string.dialog_ok, (di, what) -> okListener.onClick(null));

        return builder.create();
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    private void setupDialog() {
        reportNameEditText.setText(viewModel.getPresenter().Name);
        reportDescriptionEditText.setText(viewModel.getPresenter().Description);

        RxTextView.textChanges(reportNameEditText)
                .doOnEach(x -> refreshDialogOkButton(!StringUtils.isEmpty(x.getValue()) && !StringUtils.isEmpty(reportDescriptionEditText.getText())))
                .subscribe();
        RxTextView.textChanges(reportDescriptionEditText)
                .doOnEach(x -> refreshDialogOkButton(!StringUtils.isEmpty(reportNameEditText.getText()) && !StringUtils.isEmpty(x.getValue())))
                .subscribe();
    }

    private void refreshDialogOkButton(boolean enabled) {
        if (getDialog() != null) {
            Button button = ((AlertDialog) getDialog()).getButton(AlertDialog.BUTTON_POSITIVE);
            if (button != null) {
                button.setEnabled(enabled);
            }
        }
    }
}
