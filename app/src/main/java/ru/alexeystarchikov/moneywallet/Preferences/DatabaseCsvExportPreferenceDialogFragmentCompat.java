package ru.alexeystarchikov.moneywallet.Preferences;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import androidx.preference.PreferenceDialogFragmentCompat;

import com.microsoft.appcenter.crashes.Crashes;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.OnClick;
import butterknife.OnTouch;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.BuildConfig;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.DataExport.CsvDataExporter;
import ru.alexeystarchikov.moneywallet.Dialogs.AccountSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.models.Account;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;

public class DatabaseCsvExportPreferenceDialogFragmentCompat extends PreferenceDialogFragmentCompat {
    static DatabaseCsvExportPreferenceDialogFragmentCompat newInstance(String key) {
        final DatabaseCsvExportPreferenceDialogFragmentCompat fragment = new DatabaseCsvExportPreferenceDialogFragmentCompat();
        final Bundle b = new Bundle(1);
        b.putString(ARG_KEY, key);
        fragment.setArguments(b);

        return fragment;
    }

    @Inject
    MoneyWalletDatabase database;
    @BindView(R.id.all_accounts)
    CheckBox allAccountsCheckBox;
    @BindView(R.id.account_include)
    View accountIncludeView;
    @BindView(R.id.transaction_edit_account)
    Button accountButton;
    @BindView(R.id.start_date)
    TextView startDateTextView;
    @BindView(R.id.end_date)
    TextView endDateTextView;

    private Unbinder unbinder;
    private boolean allAccounts;
    private Account account;
    private Date startDate;
    private Date endDate;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) (getActivity()).getApplication()).getAppComponent().inject(this);
        }

        allAccounts = true;
        account = database.getAccountDao().all().get(0);
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        if (!database.getTransactionDao().noTransactions())
            calendar.setTime(database.getTransactionDao().getMinDate());
        DateTimeHelper.resetTime(calendar);
        startDate = calendar.getTime();
        if (!database.getTransactionDao().noTransactions())
            calendar.setTime(database.getTransactionDao().getMaxDate());
        DateTimeHelper.resetTime(calendar);
        endDate = calendar.getTime();
    }

    @Override
    protected void onBindDialogView(View view) {
        super.onBindDialogView(view);

        unbinder = ButterKnife.bind(this, view);

        allAccountsCheckBox.setChecked(allAccounts);
        accountButton.setText(account.getName());
        java.text.DateFormat dateFormat = DateFormat.getDateFormat(getActivity());
        startDateTextView.setText(dateFormat.format(startDate));
        endDateTextView.setText(dateFormat.format(endDate));
    }

    @Override
    public void onDialogClosed(boolean positiveResult) {
        if (!positiveResult || getActivity() == null)
            return;

        File exportFolder = new File(getActivity().getFilesDir().getPath() + "/exports");
        if (!exportFolder.exists()) {
            if (!exportFolder.mkdir()) {
                return;
            }
        } else {
            File[] files = exportFolder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (!file.delete()) {
                        Log.e(this.getClass().getSimpleName(), "Not able to delete file " + file.getName());
                    }
                }
            }
        }

        String filename = (allAccounts
                ? "MoneyWallet " + new SimpleDateFormat("dd-MM-yyyy HH-mm-ss", Locale.getDefault()).format(Calendar.getInstance(Locale.getDefault()).getTime())
                : account.getName()
        ) + ".csv";
        try {
            FileOutputStream os = new FileOutputStream(exportFolder.getPath() + "/" + filename);
            CsvDataExporter exporter = new CsvDataExporter(getActivity(), database);
            Calendar calendar = Calendar.getInstance(Locale.getDefault());
            calendar.setTime(endDate);
            calendar.add(Calendar.DATE, 1);
            if (allAccounts)
                exporter.exportAllAccounts(startDate, calendar.getTime(), os);
            else
                exporter.exportSingleAccount(startDate, calendar.getTime(), account.getId(), os);
        } catch (Exception e) {
            Map<String, String> properties = new HashMap<String, String>() {{
                put("Source", "CsvExport");
                put("AllAccounts", Boolean.toString(allAccounts));
                java.text.DateFormat dateFormat = DateFormat.getDateFormat(getActivity());
                put("startDate", dateFormat.format(startDate));
                put("endDate", dateFormat.format(endDate));
                put("Filename", filename);
                put("ExportDateFormat", PreferencesHelper.getExportDateFormat(getActivity()));
                put("ExportDecimalSeparator", PreferencesHelper.getExportDecimalSeparator(getActivity()));
                put("ExportGroupSeparator", PreferencesHelper.getExportGroupSeparator(getActivity()));
            }};
            Crashes.trackError(e, properties, null);
            new AlertDialog.Builder(getActivity())
                    .setTitle(R.string.prefs_database_export_csv_title)
                    .setMessage(getString(R.string.prefs_database_export_csv_error, e.getMessage()))
                    .setPositiveButton(R.string.dialog_contact_support, (di, w) -> {
                        Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
                        emailIntent.setType("plain/text");
                        emailIntent.putExtra(Intent.EXTRA_EMAIL, new String[]{"wp7apps@mail.ru"});
                        emailIntent.putExtra(Intent.EXTRA_SUBJECT, String.format("#MoneyWallet %s support request", BuildConfig.VERSION_NAME));
                        emailIntent.putExtra(Intent.EXTRA_TEXT, String.format(Locale.getDefault(), "App %s\nAndroid %s SDK%d\n%s, %s\nError while CSV export (%s)", BuildConfig.VERSION_NAME, Build.VERSION.RELEASE, Build.VERSION.SDK_INT, Build.MANUFACTURER, Build.MODEL, e.getMessage()));
                        startActivity(Intent.createChooser(emailIntent, "Send email..."));
                    })
                    .setNegativeButton(R.string.dialog_ignore, null)
                    .create()
                    .show();
            return;
        }

        File file = new File(exportFolder, filename);
        Intent shareIntent = new Intent();
        shareIntent.setAction(Intent.ACTION_SEND);
        shareIntent.setType("text/csv");
        shareIntent.putExtra(Intent.EXTRA_STREAM, FileProvider.getUriForFile(getActivity(), BuildConfig.APPLICATION_ID, file));
        startActivity(Intent.createChooser(shareIntent, getResources().getText(R.string.prefs_database_export_csv_select_target_title)));
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @OnCheckedChanged(R.id.all_accounts)
    void allAccountsChanged(boolean flag) {
        allAccounts = flag;
        accountIncludeView.setVisibility(allAccounts ? View.GONE : View.VISIBLE);
    }

    @OnClick(R.id.transaction_edit_account)
    void accountClick() {
        AccountSelectionDialogFragment.select(getParentFragmentManager(), account)
                .doOnSuccess(x -> {
                    account = x;
                    accountButton.setText(x.getName());
                })
                .subscribe();
    }

    @OnClick(R.id.fields_order)
    void fieldsOrderClick() {
        if (getActivity() != null)
            new CsvFieldsOrderDialogFragment().show(getActivity().getSupportFragmentManager(), "CsvExportFieldsOrder");
    }

    @OnClick(R.id.date_format)
    void dateFormatClick() {
        if (getActivity() != null)
            new CsvDataFormatDialogFragment().show(getActivity().getSupportFragmentManager(), "CsvDateFormat");
    }

    @OnClick({R.id.start_date, R.id.end_date})
    void dateClick(View v) {
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.setTime(v.getId() == R.id.start_date ? startDate : endDate);
        if (getContext() != null) {
            DatePickerDialog datePickerDialog = new DatePickerDialog(getContext(),
                    (datePicker, year, month, dayOfMonth) -> {
                        Calendar calendar2 = Calendar.getInstance(Locale.getDefault());
                        calendar.setTime(v.getId() == R.id.start_date ? startDate : endDate);
                        calendar2.set(Calendar.YEAR, year);
                        calendar2.set(Calendar.MONTH, month);
                        calendar2.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                        if (v.getId() == R.id.start_date) {
                            startDate = calendar2.getTime();
                        } else {
                            endDate = calendar2.getTime();
                        }
                        java.text.DateFormat dateFormat = DateFormat.getDateFormat(getActivity());
                        startDateTextView.setText(dateFormat.format(startDate));
                        endDateTextView.setText(dateFormat.format(endDate));
                    },
                    calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)
            );
            datePickerDialog.show();
        }
    }

    @OnTouch({R.id.start_date, R.id.end_date})
    boolean dateTimeTouch(TextView v, MotionEvent event) {
        final int DRAWABLE_LEFT = 0;
//                final int DRAWABLE_TOP = 1;
//                final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;

        final Drawable[] drawables = v.getCompoundDrawables();
        if (drawables.length > 0 && event.getAction() == MotionEvent.ACTION_UP) {
            if (event.getX() <= drawables[DRAWABLE_LEFT].getBounds().width()) {
                v.callOnClick();
                return true;
            } else {
                return v.performClick();
            }
        }
        return false;
    }
}
