package ru.alexeystarchikov.moneywallet.helpers;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;

import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import com.huawei.agconnect.crash.AGConnectCrash;
import com.huawei.hms.analytics.HiAnalytics;
import com.microsoft.appcenter.analytics.Analytics;
import com.microsoft.appcenter.crashes.Crashes;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xms.g.utils.GlobalEnvSetting;

import java.io.File;
import java.io.StringReader;
import java.math.BigDecimal;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import ru.alexeystarchikov.moneywallet.BuildConfig;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.OptionDao;
import ru.alexeystarchikov.moneywallet.Encryption;
import ru.alexeystarchikov.moneywallet.models.Account;
import ru.alexeystarchikov.moneywallet.models.Option;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ConfirmStatus;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportDateRange;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportFrequency;
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.AccountBalanceReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.DailyExpensesReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.DynamicsInCategoriesReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ExpenseCategoriesReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.IncomeCategoriesReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.NetWorthReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ProfitAndLossReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ProjectsReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReceiversReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.TagsReportViewModel;
import ru.alexeystarchikov.moneywallet.StringUtils;

public final class PreferencesHelper {
    private static final String PREFS_VERSION = "prefs_version";

    public static final String PRO_VERSION = "pro_version";
    public static final String PRO_VERSION_HMS = "pro_version_hms";
    public static final String PRO_VERSION_AVAILABILITY = "has_pro_version";
    static final String APP_THEME = "app_theme";
    public static final String VIEW_GROUPS_OF_ACCOUNTS = "view_groups_of_accounts";
    public static final String LAST_USED_ACCOUNT_ID = "last_used_account_id";
    public static final String FILL_SPLIT_FROM_RECEIPT = "scan_fill_split";
    public static final String ACCOUNTS_ORDER = "accounts_order";
    public static final String SHOW_CLOSED_ACCOUNTS = "show_closed_accounts";
    public static final String USE_LOCATION_BY_DEFAULT = "default_location_usage";
    public static final String SHOW_TRANSACTION_TIME = "show_transaction_time";
    private static final String RESET_DATABASE_SETTINGS = "clear_database";
    public static final String AUTO_FILLING_FIELDS = "auto_filling_fields";
    public static final String PRESERVE_DECIMALS = "preserve_decimals";
    public static final String APP_EXIT_CONFIRMATION = "app_exit_confirmation";
    public static final String SCHEDULE_EXECUTION_CONFIRMATION = "schedule_execution_confirmation";
    public static final String TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION = "transaction_changes_cancellation_confirmation";
    public static final String DATABASE_AUTO_BACKUP = "auto_backup";
    public static final String DATABASE_AUTO_BACKUP_PERIOD = "auto_backup_period";
    public static final String PASSWORD_PIN_VALUE = "password_pin_value";
    public static final String PASSWORD_PROTECTION = "password_protection";
    public static final String BIOMETRICS_PROTECTION = "security_biometrics";
    private static final String PROTECT_QUICK_INPUT = "protect_quick_input";
    public static final String LOCK_IN_BACKGROUND = "lock_in_background";
    private static final String EXPORT_DECIMAL_SEPARATOR = "export_decimal_separator";
    private static final String EXPORT_GROUP_SEPARATOR = "export_group_separator";
    private static final String EXPORT_DATE_FORMAT = "export_date_format";
    public static final String EXPORT_FIELDS_ORDER = "export_fields_order";
    public static final String SHARED_DATA_ENABLED = "shared_data_enabled";
    public static final String SHARED_DATA_SUBSCRIBERS = "shared_data_subscribers";
    public static final String SHARED_DATA_DEVICE_NAME = "shared_data_device_name";
    public static final String TRANSACTION_DATE_FORMAT = "transaction_date_format";
    public static final String FNS_LK_LOGIN = "fns_lk_login";
    public static final String FNS_LK_PASSWORD = "fns_lk_password";

    public static final String TRANSACTION_AUTO_FILL = "transactionautofill";
    private static final String TRANSACTION_AUTO_CORRECT_AMOUNT = "autocorrectamount";

    private static final String NEED_RELOAD_KEY = BuildConfig.APPLICATION_ID + "_needReload";

    //Containers
    public static final String CUSTOM_REPORTS_CONTAINER = "CustomReports";
    public static final String TRANSACTION_FIELDS_ORDER_CONTAINER = "TransactionFieldsOrder";

    @SuppressLint("HardwareIds")
    public static void fillDefaultValues(Context context) {
        PreferenceManager.setDefaultValues(context, R.xml.preferences_security, false);
        PreferenceManager.setDefaultValues(context, R.xml.preferences_application, false);
        PreferenceManager.setDefaultValues(context, R.xml.preferences_transactions, false);
        PreferenceManager.setDefaultValues(context, R.xml.preferences_database, false);
        PreferenceManager.setDefaultValues(context, R.xml.preferences_shared_data, false);
        PreferenceManager.setDefaultValues(context, R.xml.preferences_analytics, false);

        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        if (StringUtils.isEmpty(sharedPreferences.getString(SHARED_DATA_DEVICE_NAME, null))) {
            sharedPreferences.edit().putString(
                    SHARED_DATA_DEVICE_NAME,
                    Settings.Secure.getString(context.getContentResolver(),
                            Settings.Secure.ANDROID_ID)).apply();
        }

        //Updating preferences
        int version = sharedPreferences.getInt(PREFS_VERSION, 0);
        if (version < 1) {
            SharedPreferences reportPrefs = context.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = reportPrefs.edit();
            for (int i = 0; i < reportPrefs.getInt("Count", 0); ++i) {
                String className = reportPrefs.getString("Class" + i, "");
                if (!className.endsWith("ReportViewModel")) {
                    int idx = className.lastIndexOf("ViewModel");
                    className = className.substring(0, idx) + "ReportViewModel";
                    editor.putString("Class" + i, className);
                }
            }
            editor.apply();
        }
        if (version < 2) {
            SharedPreferences reportPrefs = context.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = reportPrefs.edit();
            for (int i = 0; i < reportPrefs.getInt("Count", 0); ++i) {
                String className = reportPrefs.getString("Class" + i, "");
                className = className
                        .replace(".Reports.ReportViewModels.", ".Reports.ViewModels.")
                        .replace("ReportReportViewModel", "ReportViewModel");
                editor.putString("Class" + i, className);
            }
            editor.apply();
        }
        if (version < 3) {
            BigDecimal mDayIncome = BigDecimal.valueOf(sharedPreferences.getLong("review_day_income_val", 0), sharedPreferences.getInt("review_day_income_scale", 0));
            BigDecimal mDayExpense = BigDecimal.valueOf(sharedPreferences.getLong("review_day_expense_val", 0), sharedPreferences.getInt("review_day_expense_scale", 0));
            BigDecimal mWeekIncome = BigDecimal.valueOf(sharedPreferences.getLong("review_week_income_val", 0), sharedPreferences.getInt("review_week_income_scale", 0));
            BigDecimal mWeekExpense = BigDecimal.valueOf(sharedPreferences.getLong("review_week_expense_val", 0), sharedPreferences.getInt("review_week_expense_scale", 0));
            BigDecimal mMonthIncome = BigDecimal.valueOf(sharedPreferences.getLong("review_month_income_val", 0), sharedPreferences.getInt("review_month_income_scale", 0));
            BigDecimal mMonthExpense = BigDecimal.valueOf(sharedPreferences.getLong("review_month_expense_val", 0), sharedPreferences.getInt("review_month_expense_scale", 0));
            BigDecimal mTotalBalance = BigDecimal.valueOf(sharedPreferences.getLong("review_total_balance_val", 0), sharedPreferences.getInt("review_total_balance_scale", 0));
            sharedPreferences.edit()
                    .remove("review_day_income_val")
                    .remove("review_day_income_scale")
                    .remove("review_day_expense_val")
                    .remove("review_day_expense_scale")
                    .remove("review_week_income_val")
                    .remove("review_week_income_scale")
                    .remove("review_week_expense_val")
                    .remove("review_week_expense_scale")
                    .remove("review_month_income_val")
                    .remove("review_month_income_scale")
                    .remove("review_month_expense_val")
                    .remove("review_month_expense_scale")
                    .remove("review_total_balance_val")
                    .remove("review_total_balance_scale")
                    .putString("review_day_income", mDayIncome.toString())
                    .putString("review_day_expense", mDayExpense.toString())
                    .putString("review_week_income", mWeekIncome.toString())
                    .putString("review_week_expense", mWeekExpense.toString())
                    .putString("review_month_income", mMonthIncome.toString())
                    .putString("review_month_expense", mMonthExpense.toString())
                    .putString("review_total_balance", mTotalBalance.toString())
                    .apply();
            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.apply();
        }
        if (version < 4) {
            SharedPreferences reportPrefs = context.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = reportPrefs.edit();
            for (int i = 0; i < reportPrefs.getInt("Count", 0); ++i) {
                String className = reportPrefs.getString("Class" + i, "");
                if (!className.endsWith(".AccountBalanceViewModel")) {
                    className = className.replace(".AccountBalanceViewModel", ".AccountBalanceReportViewModel");
                    editor.putString("Class" + i, className);
                }
            }
            editor.apply();
        }
        if (version < 5) {
            // Fixing some report rename
            SharedPreferences reportPrefs = context.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = reportPrefs.edit();
            for (int i = 0; i < reportPrefs.getInt("Count", 0); ++i) {
                String className = reportPrefs.getString("Class" + i, "");
                if (className.endsWith("ReportReportViewModel")) {
                    int idx = className.lastIndexOf("ReportReportViewModel");
                    className = className.substring(0, idx) + "ReportViewModel";
                    editor.putString("Class" + i, className);
                }
            }
            editor.apply();
        }
        if (version < 6) {
            boolean enabled = sharedPreferences.getBoolean("sync_enabled", false);
            String subscribers = sharedPreferences.getString("sync_subscribers", "");
            String deviceName = sharedPreferences.getString("sync_device_name", "");
            sharedPreferences.edit()
                    .remove("sync_enabled")
                    .remove("sync_subscribers")
                    .remove("sync_device_name")
                    .putBoolean(SHARED_DATA_ENABLED, enabled)
                    .putString(SHARED_DATA_SUBSCRIBERS, subscribers)
                    .putString(SHARED_DATA_DEVICE_NAME, deviceName)
                    .apply();
        }
        if (version < 7) {
            SharedPreferences oneDrivePrefs = context.getSharedPreferences("ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper", Context.MODE_PRIVATE);
            if (!StringUtils.isEmpty(sharedPreferences.getString(SHARED_DATA_DEVICE_NAME, "")) && !oneDrivePrefs.getBoolean("Registered", false) && sharedPreferences.getBoolean(SHARED_DATA_ENABLED, false)) {
                oneDrivePrefs.edit()
                        .putBoolean("Registered", true)
                        .apply();
            }
        }

        sharedPreferences.edit().putInt(PREFS_VERSION, 7).apply();
    }

    public static void readyToRestore(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        if (sharedPreferences != null) {
            sharedPreferences.edit().putBoolean(NEED_RELOAD_KEY, true).apply();
        }
    }

    public static boolean isReadyToRestore(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        if (sharedPreferences != null) {
            return sharedPreferences.getBoolean(NEED_RELOAD_KEY, false);
        }
        return false;
    }

    public static void restoreDone(Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        if (sharedPreferences != null) {
            sharedPreferences.edit().remove(NEED_RELOAD_KEY).apply();
        }
    }

    private static final String APPLICATION_PREFIX = "application.";
    private static final String TAG = PreferencesHelper.class.getSimpleName();

    public static void restoreValues(Activity activity, List<Option> options) {
        //Removing custom reports
        activity.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply();

        //Removing report preferences
        File prefsDir = new File(activity.getApplicationInfo().dataDir, "shared_prefs");
        if (prefsDir.exists() && prefsDir.isDirectory()) {
            String[] list = prefsDir.list();
            if (list != null) {
                for (String reportPrefName : list) {
                    if (reportPrefName.startsWith("Report")) {
                        reportPrefName = reportPrefName.replace(".xml", "");
                        SharedPreferences preferences = activity.getSharedPreferences(reportPrefName, Context.MODE_PRIVATE);
                        Log.d(TAG, reportPrefName + " size:" + preferences.getAll().size());
                        preferences
                                .edit()
                                .clear()
                                .apply();
                    }
                }
            }
        }

        activity.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE).edit().clear().apply();
        activity.getSharedPreferences(TRANSACTION_FIELDS_ORDER_CONTAINER, Context.MODE_PRIVATE).edit().clear().apply();

        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(activity);
        SharedPreferences.Editor editor = preferences.edit();
//        editor.clear();
        for (Option option : options) {
            switch (option.getName().toLowerCase()) {
                case APPLICATION_PREFIX + "theme":
                    editor.putString(APP_THEME, option.getValue());
                    break;
                case APPLICATION_PREFIX + "currentlanguage":
                    if (option.getValue() != null && option.getValue().length() > 0 && !option.getValue().equals("System")) {
                        editor.putString("app_language", option.getValue());
                    } else {
                        editor.remove("app_language");
                    }
                    break;
                case APPLICATION_PREFIX + "lastusedaccountid":
                    editor.putInt(LAST_USED_ACCOUNT_ID, Integer.parseInt(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "lastusedcategoryid":
                    editor.putInt("last_used_category_id", Integer.parseInt(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "lastusedtransferaccountid":
                    editor.putInt("last_used_transfer_account_id", Integer.parseInt(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "lastusedprojectid":
                    editor.putInt("last_used_project_id", Integer.parseInt(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "accountsorder":
                    List<String> ids = new ArrayList<>();
                    if (!StringUtils.isEmpty(option.getValue())) {
                        for (String pair : option.getValue().split("&")) {
                            String[] items = pair.split("=");
                            if (items.length > 1) {
                                ids.add(items[1]);
                            }
                        }
                    }
                    editor.putString(ACCOUNTS_ORDER, TextUtils.join(",", ids));
                    break;
                case APPLICATION_PREFIX + "viewclosedaccount":
                    editor.putBoolean(SHOW_CLOSED_ACCOUNTS, Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "activatereceiversearch":
                    editor.putBoolean("activate_receiver_search", Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "activatecategorysearch":
                    editor.putBoolean("activate_category_search", Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "activateprojectsearch":
                    editor.putBoolean("activate_project_search", Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "defaultlocationusage":
                    editor.putBoolean(USE_LOCATION_BY_DEFAULT, Boolean.parseBoolean(option.getValue()));
                    break;
                case "customreports":
                    restoreCustomReports(activity, option.getValue(), options);
                    break;
                case APPLICATION_PREFIX + "viewgroupsofaccounts":
                    editor.putBoolean(VIEW_GROUPS_OF_ACCOUNTS, Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "fillsplitfromreceipt":
                    editor.putBoolean(FILL_SPLIT_FROM_RECEIPT, Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "fnslklogin":
                    editor.putString(FNS_LK_LOGIN, option.getValue());
                    break;
                case APPLICATION_PREFIX + "fnslkpassword":
                    editor.putString(FNS_LK_PASSWORD, option.getValue());
                    break;
                case APPLICATION_PREFIX + "crashesenabled":
                    editor.putBoolean("crash_reports_enabled", Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "crashesautosend":
                    editor.putBoolean("crash_reports_auto_send", Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "analyticsenabled":
                    editor.putBoolean("analytics_enabled", Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "showtransactiontime":
                    editor.putBoolean(SHOW_TRANSACTION_TIME, Boolean.parseBoolean(option.getValue()));
                    break;
                case "container_transactiobeditfieldsorder":
                    restoreTransactionFieldsOrder(activity, option.getValue());
                    break;
                case APPLICATION_PREFIX + "resetdatabasesettings":
                    editor.putString(RESET_DATABASE_SETTINGS, option.getValue());
                    break;
                case APPLICATION_PREFIX + "autofillingfields":
                    if (!StringUtils.isEmpty(option.getValue())) {
                        List<String> values = new ArrayList<>();
                        for (String pair : option.getValue().split("&")) {
                            String[] items = pair.split("=");
                            if (items.length > 1 && items[1].equals("True")) {
                                values.add(items[0]);
                            }
                        }
                        editor.putString(AUTO_FILLING_FIELDS, TextUtils.join(",", values));
                    }
                    break;
                case APPLICATION_PREFIX + "containers":
                    restoreDefaultReports(activity, option.getValue(), options);
                    break;
                case APPLICATION_PREFIX + "preservedecimals":
                    editor.putBoolean(PRESERVE_DECIMALS, Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "appexitconfirmation":
                    editor.putBoolean(APP_EXIT_CONFIRMATION, Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "scheduleexecuteconfirmation":
                    editor.putBoolean(SCHEDULE_EXECUTION_CONFIRMATION, Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "transactionchangescancellationconfirmation":
                    editor.putBoolean(TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION, Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "transactiondateformat":
                    editor.putString(TRANSACTION_DATE_FORMAT, option.getValue());
                    break;
//                case APPLICATION_PREFIX + "automaticallybackupdatabase":
//                    editor.putBoolean(DATABASE_AUTO_BACKUP, Boolean.parseBoolean(option.getValue()));
//                    break;
//                case APPLICATION_PREFIX + "halfhourscountautomaticalbackupperiod":
//                    int period = Integer.parseInt(option.getValue()) / 2 / 24;
//                    if (period == 1)
//                        editor.putString(DATABASE_AUTO_BACKUP_PERIOD, "1day");
//                    else if (period == 3)
//                        editor.putString(DATABASE_AUTO_BACKUP_PERIOD, "3days");
//                    else if (period == 7)
//                        editor.putString(DATABASE_AUTO_BACKUP_PERIOD, "7days");
//                    break;
                case APPLICATION_PREFIX + "passwordprotection":
                    editor.putBoolean(PASSWORD_PROTECTION, Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "protectquickinput":
                    editor.putBoolean(PROTECT_QUICK_INPUT, Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "lockinbackground":
                    editor.putBoolean(LOCK_IN_BACKGROUND, Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "biometricsprotection":
                    editor.putBoolean(BIOMETRICS_PROTECTION, Boolean.parseBoolean(option.getValue()));
                    break;
                case APPLICATION_PREFIX + "exportdecimalseparator":
                    editor.putString(EXPORT_DECIMAL_SEPARATOR, option.getValue());
                    break;
                case APPLICATION_PREFIX + "exportgroupseparator":
                    editor.putString(EXPORT_GROUP_SEPARATOR, option.getValue());
                    break;
                case APPLICATION_PREFIX + "exportdateformat":
                    editor.putString(EXPORT_DATE_FORMAT, option.getValue());
                    break;
                case APPLICATION_PREFIX + "fieldsorder":
                    editor.putString(EXPORT_FIELDS_ORDER, option.getValue());
                    break;
                case PREFS_VERSION:
                    editor.putInt(PREFS_VERSION, Integer.parseInt(option.getValue()));
                    break;
            }
        }
        //Removing review data
        resetReview(editor);
        editor.apply();
    }

    public static void resetReview(Fragment fragment) {
        Context context = fragment.getContext();
        if (context != null) {
            resetReview(context);
        }
    }

    public static void resetReview(Context context) {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        SharedPreferences.Editor editor = preferences.edit();
        resetReview(editor);
        editor.apply();
    }

    private static void resetReview(SharedPreferences.Editor editor) {
        editor
                .remove("review_day_income")
                .remove("review_day_expense")
                .remove("review_week_income")
                .remove("review_week_expense")
                .remove("review_month_income")
                .remove("review_month_expense")
                .remove("review_total_balance")
                .remove("review_last_update_date");
    }

    public static boolean isProVersion(Context context) {
//        if (BuildConfig.DEBUG)
//            return true;

        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        return sharedPreferences.getBoolean(PRO_VERSION_AVAILABILITY, false);
    }

    private static void restoreCustomReports(Activity activity, String xmlString, List<Option> options) {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        HashMap<String, String> configs = new HashMap<>();
        try {
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document dom = builder.parse(new InputSource(new StringReader(xmlString)));
            Element root = dom.getDocumentElement();
            NodeList parentNodes = root.getChildNodes();
            SharedPreferences prefs = activity.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE);
            SharedPreferences.Editor prefsEditor = prefs.edit();
            prefsEditor.clear();
            int index = 0;
            for (int i = 0; i < parentNodes.getLength(); ++i) {
                Node parentNode = parentNodes.item(i);
                NodeList reportInfoNodes = parentNode.getChildNodes();
                String configName = "";
                String name = "";
                String description = "";
                String className = "";
                for (int j = 0; j < reportInfoNodes.getLength(); ++j) {
                    Node childNode = reportInfoNodes.item(j);
                    String value = childNode.getTextContent();
                    switch (childNode.getNodeName()) {
                        case "ConfigName":
                            configName = value;
                            break;
                        case "Description":
                            description = value;
                            break;
                        case "Name":
                            name = value;
                            break;
                        case "ReportType":
                            className = getReportClassName(value);
                            break;
                    }
                }
                if (!StringUtils.isEmpty(name) && !StringUtils.isEmpty(configName)
                        && !StringUtils.isEmpty(className)) {
                    prefsEditor.putString("ConfigName" + index, configName);
                    if (!StringUtils.isEmpty(description)) {
                        prefsEditor.putString("Description" + index, description);
                    }
                    prefsEditor.putString("Name" + index, name);
                    prefsEditor.putString("Class" + index, className);
                    configs.put(configName, className);
                    ++index;
                }
            }
            if (index > 0) {
                prefsEditor.putInt("Count", index);
            }
            prefsEditor.apply();
        } catch (Exception e) {
            Map<String, String> properties = new HashMap<String, String>() {{
                put("Source", "PreferencesHelper.restoreCustomReports");
                put("xmlString", xmlString);
            }};
            Crashes.trackError(e, properties, null);
        }
        if (!configs.isEmpty()) {
            for (String config : configs.keySet()) {
                for (Option opt : options) {
                    if (opt.getName().startsWith("container_report_") && opt.getName().endsWith(config)) {
                        String className = configs.get(config);
                        SharedPreferences prefs = activity.getSharedPreferences(
                                String.format(
                                        "Report_%s_%s",
                                        className,
                                        config),
                                Context.MODE_PRIVATE);
                        processReportConfiguration(prefs, opt.getValue());
                        break;
                    }
                }
            }
        }
    }

    private static void processReportConfiguration(SharedPreferences preferences, String preferencesXmlString) {
        SharedPreferences.Editor editor = preferences.edit();
        editor.clear();
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        try {
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document dom = builder.parse(new InputSource(new StringReader(preferencesXmlString)));
            Element root = dom.getDocumentElement();
            NodeList parentNodes = root.getChildNodes();
            for (int i = 0; i < parentNodes.getLength(); ++i) {
                Node containerNode = parentNodes.item(i);
                String name = null, value = null;
                NodeList containerItems = containerNode.getChildNodes();
                for (int j = 0; j < containerItems.getLength(); ++j) {
                    Node node = containerItems.item(j);
                    if (node.getNodeName().equals("Name")) {
                        name = node.getTextContent();
                    } else if (node.getNodeName().equals("Value")) {
                        value = node.getTextContent();
                    }
                }
                if (!StringUtils.isEmpty(name) && !StringUtils.isEmpty(value)) {
                    Document valueDom = builder.parse(new InputSource(new StringReader(value)));
                    Element valueRoot = valueDom.getDocumentElement();
                    switch (name) {
                        case ReportConfiguration.DateRangeName:
                            editor.putInt(name, ReportDateRange.valueOf(valueRoot.getTextContent()).ordinal());
                            break;
                        case ReportConfiguration.DateRangeStartName:
                        case ReportConfiguration.DateRangeEndName:
                            editor.putString(name, valueRoot.getTextContent().replaceAll("Z$", "+0000"));
                            break;
                        case ReportConfiguration.AccountsName:
                        case ReportConfiguration.CategoriesName:
                        case ReportConfiguration.ProjectsName:
                        case ReportConfiguration.ReceiversName:
                        case ReportConfiguration.TagsName:
                            List<String> set = new ArrayList<>();
                            NodeList nodeList = valueRoot.getChildNodes();
                            for (int k = 0; k < nodeList.getLength(); ++k) {
                                String content = nodeList.item(k).getTextContent();
                                try {
                                    int v = Integer.parseInt(content);
                                    set.add(Integer.toString(v));
                                } catch (NumberFormatException ignored) {
                                }
                            }
                            editor.putString(name, TextUtils.join(",", set));
                            break;
                        case ReportConfiguration.CurrencyIdName:
                        case ReportConfiguration.AccountIdName:
                            editor.putInt(name, Integer.parseInt(valueRoot.getTextContent()));
                            break;
                        case ReportConfiguration.ReportFrequencyName:
                            editor.putInt(name, ReportFrequency.valueOf(valueRoot.getTextContent()).ordinal());
                            break;
                        case ReportConfiguration.IncludeSubcategoriesName:
                        case ReportConfiguration.SplitCategoriesName:
                        case ReportConfiguration.SplitProjectsName:
                        case ReportConfiguration.IncludeEmptyReceiverName:
                        case ReportConfiguration.IncludeEmptyCategoryName:
                        case ReportConfiguration.IncludeEmptyProjectName:
                        case ReportConfiguration.WithoutTagsName:
                            editor.putBoolean(name, Boolean.parseBoolean(valueRoot.getTextContent()));
                            break;
                        case ReportConfiguration.ConfirmStatusName:
                            editor.putInt(name, ConfirmStatus.valueOf(valueRoot.getTextContent()).ordinal());
                            break;
                    }
                }
            }
        } catch (Exception e) {
            Map<String, String> properties = new HashMap<String, String>() {{
                put("Source", "PreferencesHelper.processReportConfiguration");
                put("preferencesXmlString", preferencesXmlString);
            }};
            Crashes.trackError(e, properties, null);
        }
        editor.apply();
    }

    private static void restoreTransactionFieldsOrder(Activity activity, String xmlString) {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        try {
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document dom = builder.parse(new InputSource(new StringReader(xmlString)));
            Element root = dom.getDocumentElement();
            NodeList valueNodes = root.getElementsByTagName("ContainerValue");
            SharedPreferences prefs = activity.getSharedPreferences(TRANSACTION_FIELDS_ORDER_CONTAINER, Context.MODE_PRIVATE);
            SharedPreferences.Editor prefsEditor = prefs.edit();
            prefsEditor.clear();
            for (int i = 0; i < valueNodes.getLength(); ++i) {
                Node valueNode = valueNodes.item(i);
                NodeList subNodes = valueNode.getChildNodes();
                String fieldName = "";
                int fieldPosition = -1;
                for (int j = 0; j < subNodes.getLength(); ++j) {
                    Node childNode = subNodes.item(j);
                    String value = childNode.getTextContent();
                    switch (childNode.getNodeName()) {
                        case "Name":
                            fieldName = value;
                            break;
                        case "Value":
                            fieldPosition = extractIntFromXml(value);
                            break;
                    }
                }
                if (!StringUtils.isEmpty(fieldName) && fieldPosition >= 0) {
                    prefsEditor.putInt(fieldName, fieldPosition);
                }
            }
            prefsEditor.apply();
        } catch (Exception e) {
            Map<String, String> properties = new HashMap<String, String>() {{
                put("Source", "PreferencesHelper.restoreTransactionFieldsOrder");
                put("xmlString", xmlString);
            }};
            Crashes.trackError(e, properties, null);
        }
    }

    private static int extractIntFromXml(String xmlString) {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        try {
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document dom = builder.parse(new InputSource(new StringReader(xmlString)));
            Element root = dom.getDocumentElement();
            return Integer.parseInt(root.getTextContent());
        } catch (Exception e) {
            Map<String, String> properties = new HashMap<String, String>() {{
                put("Source", "PreferencesHelper.extractIntFromXml");
                put("xmlString", xmlString);
            }};
            Crashes.trackError(e, properties, null);
            return -1;
        }
    }

    private static void restoreDefaultReports(Activity activity, String containers, List<Option> options) {
        for (String containerName : containers.split(",")) {
            if (containerName.startsWith("Report_") && containerName.endsWith("_Default")) {
                for (Option opt : options) {
                    if (opt.getName().startsWith("container_" + containerName.toLowerCase())) {
                        String className = getReportClassName(
                                containerName.replace("Report_", "").replace("_Default", "")
                        );
                        if (!StringUtils.isEmpty(className)) {
                            SharedPreferences prefs = activity.getSharedPreferences(
                                    String.format(
                                            "Report_%s_%s",
                                            className,
                                            "Default"),
                                    Context.MODE_PRIVATE);
                            processReportConfiguration(prefs, opt.getValue());
                        }
                        break;
                    }
                }
            }
        }
    }

    private static String getReportClassName(String className) {
        switch (className) {
            case "MoneyWallet.Reports.ViewModel.AccountBalanceViewModel":
                return AccountBalanceReportViewModel.class.getName();
            case "MoneyWallet.Reports.ViewModel.DailyExpensesViewModel":
                return DailyExpensesReportViewModel.class.getName();
            case "MoneyWallet.Reports.ViewModel.DynamicsInCategoriesViewModel":
                return DynamicsInCategoriesReportViewModel.class.getName();
            case "MoneyWallet.Reports.ViewModel.ExpenseCategoriesViewModel":
                return ExpenseCategoriesReportViewModel.class.getName();
            case "MoneyWallet.Reports.ViewModel.IncomeCategoriesViewModel":
                return IncomeCategoriesReportViewModel.class.getName();
            case "MoneyWallet.Reports.ViewModel.NetWorthViewModel":
                return NetWorthReportViewModel.class.getName();
            case "MoneyWallet.Reports.ViewModel.ProfitAndLossViewModel":
                return ProfitAndLossReportViewModel.class.getName();
            case "MoneyWallet.Reports.ViewModel.ProjectsReportViewModel":
                return ProjectsReportViewModel.class.getName();
            case "MoneyWallet.Reports.ViewModel.ReceiversViewModel":
                return ReceiversReportViewModel.class.getName();
            case "MoneyWallet.Reports.ViewModel.TagsViewModel":
                return TagsReportViewModel.class.getName();
        }
        return null;
    }

    private static String getReportExternalClassName(String reportType) {
        if (reportType.equals(AccountBalanceReportViewModel.class.getName())) {
            return "MoneyWallet.Reports.ViewModel.AccountBalanceViewModel";
        } else if (reportType.equals(DailyExpensesReportViewModel.class.getName())) {
            return "MoneyWallet.Reports.ViewModel.DailyExpensesViewModel";
        } else if (reportType.equals(DynamicsInCategoriesReportViewModel.class.getName())) {
            return "MoneyWallet.Reports.ViewModel.DynamicsInCategoriesViewModel";
        } else if (reportType.equals(ExpenseCategoriesReportViewModel.class.getName())) {
            return "MoneyWallet.Reports.ViewModel.ExpenseCategoriesViewModel";
        } else if (reportType.equals(IncomeCategoriesReportViewModel.class.getName())) {
            return "MoneyWallet.Reports.ViewModel.IncomeCategoriesViewModel";
        } else if (reportType.equals(NetWorthReportViewModel.class.getName())) {
            return "MoneyWallet.Reports.ViewModel.NetWorthViewModel";
        } else if (reportType.equals(ProfitAndLossReportViewModel.class.getName())) {
            return "MoneyWallet.Reports.ViewModel.ProfitAndLossViewModel";
        } else if (reportType.equals(ProjectsReportViewModel.class.getName())) {
            return "MoneyWallet.Reports.ViewModel.ProjectsReportViewModel";
        } else if (reportType.equals(ReceiversReportViewModel.class.getName())) {
            return "MoneyWallet.Reports.ViewModel.ReceiversViewModel";
        } else if (reportType.equals(TagsReportViewModel.class.getName())) {
            return "MoneyWallet.Reports.ViewModel.TagsViewModel";
        } else {
            return null;
        }
    }

    public static int getLastUsedAccountId(SharedPreferences preferences, MoneyWalletDatabase db) {
        int accountId = preferences.getInt(LAST_USED_ACCOUNT_ID, 0);
        if (accountId > 0 && db.getAccountDao().get(accountId) == null) {
            accountId = 0;
            preferences.edit().remove(LAST_USED_ACCOUNT_ID).apply();
        }
        return accountId;
    }

    public static String getTransactionDateFormat(SharedPreferences preferences) {
        return preferences.getString(TRANSACTION_DATE_FORMAT, "dd/MM").replace("/", ".");
    }

    public static String getExportDateFormat(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context)
                .getString(EXPORT_DATE_FORMAT, SimpleDateFormat.getDateInstance().toString());
    }

    public static void setExportDateFormat(Context context, String value) {
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit()
                .putString(EXPORT_DATE_FORMAT, value)
                .apply();
    }

    public static String getExportDecimalSeparator(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context)
                .getString(EXPORT_DECIMAL_SEPARATOR, String.valueOf(DecimalFormatSymbols.getInstance().getDecimalSeparator()));
    }

    public static void setExportDecimalSeparator(Context context, String value) {
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit()
                .putString(EXPORT_DECIMAL_SEPARATOR, value)
                .apply();
    }

    public static String getExportGroupSeparator(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context)
                .getString(EXPORT_GROUP_SEPARATOR, String.valueOf(DecimalFormatSymbols.getInstance().getGroupingSeparator()));
    }

    public static void setExportGroupSeparator(Context context, String value) {
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit()
                .putString(EXPORT_GROUP_SEPARATOR, value)
                .apply();
    }

    public static boolean isFnsEnabled(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context).getBoolean(FILL_SPLIT_FROM_RECEIPT, false)
                && !StringUtils.isEmpty(getFnsLogin(context))
                && !StringUtils.isEmpty(getFnsPassword(context));
    }

    public static void setFnsLogin(Context context, String value) {
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit()
                .putString(FNS_LK_LOGIN, Encryption.encrypt(value))
                .apply();
    }

    public static String getFnsLogin(Context context) {
        String value = PreferenceManager.getDefaultSharedPreferences(context)
                .getString(FNS_LK_LOGIN, "");
        return !StringUtils.isEmpty(value)
                ? Encryption.decrypt(value)
                : value;
    }

    public static void setFnsPassword(Context context, String value) {
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit()
                .putString(FNS_LK_PASSWORD, Encryption.encrypt(value))
                .apply();
    }

    public static String getFnsPassword(Context context) {
        String value = PreferenceManager.getDefaultSharedPreferences(context)
                .getString(FNS_LK_PASSWORD, "");
        return !StringUtils.isEmpty(value)
                ? Encryption.decrypt(value)
                : value;
    }

    public static void backupValues(Context context, OptionDao dao) {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        updateOrRemoveOptionsValue(PREFS_VERSION, PREFS_VERSION, 0, preferences, dao);
        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "viewgroupsofaccounts", VIEW_GROUPS_OF_ACCOUNTS, false, preferences, dao);
        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "theme", APP_THEME, "System", preferences, dao);

        updateOptionsValue(APPLICATION_PREFIX + TRANSACTION_AUTO_FILL, preferences.getBoolean(TRANSACTION_AUTO_FILL, true), dao);
        updateOptionsValue(APPLICATION_PREFIX + TRANSACTION_AUTO_CORRECT_AMOUNT, preferences.getBoolean(TRANSACTION_AUTO_FILL, true), dao);
        updateOptionsValue(APPLICATION_PREFIX + "preservedecimals", preferences.getBoolean(PRESERVE_DECIMALS, false), dao);
        updateOptionsValue(APPLICATION_PREFIX + "appexitconfirmation", preferences.getBoolean(APP_EXIT_CONFIRMATION, true), dao);
        updateOptionsValue(APPLICATION_PREFIX + "scheduleexecuteconfirmation", preferences.getBoolean(SCHEDULE_EXECUTION_CONFIRMATION, true), dao);
        updateOptionsValue(APPLICATION_PREFIX + "transactionchangescancellationconfirmation", preferences.getBoolean(TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION, true), dao);
        updateOptionsValue(APPLICATION_PREFIX + "transactiondateformat", getTransactionDateFormat(preferences), dao);
//        updateOptionsValue(APPLICATION_PREFIX + "automaticallybackupdatabase", preferences.getBoolean(DATABASE_AUTO_BACKUP, false), dao);
//        if (preferences.contains(DATABASE_AUTO_BACKUP_PERIOD)) {
//            String value = preferences.getString(DATABASE_AUTO_BACKUP_PERIOD, "");
//            switch (value) {
//                case "1day":
//                    value = "48";
//                    break;
//                case "3days":
//                    value = "144";
//                    break;
//                case "7days":
//                    value = "336";
//                    break;
//                default:
//                    value = "";
//                    break;
//            }
//            if (!value.isEmpty())
//                updateOptionsValue(APPLICATION_PREFIX + "halfhourscountautomaticalbackupperiod", value, dao);
//        } else {
//            removeOptionsValue(APPLICATION_PREFIX + "halfhourscountautomaticalbackupperiod", dao);
//        }
        updateOptionsValue(APPLICATION_PREFIX + "passwordprotection", preferences.getBoolean(PASSWORD_PROTECTION, false), dao);
        updateOptionsValue(APPLICATION_PREFIX + "biometricsprotection", preferences.getBoolean(BIOMETRICS_PROTECTION, false), dao);
        updateOptionsValue(APPLICATION_PREFIX + "protectquickinput", preferences.getBoolean(PROTECT_QUICK_INPUT, true), dao);
        updateOptionsValue(APPLICATION_PREFIX + "lockinbackground", preferences.getBoolean(LOCK_IN_BACKGROUND, true), dao);

        updateOptionsValue(APPLICATION_PREFIX + "viewclosedaccount", preferences.getBoolean(SHOW_CLOSED_ACCOUNTS, false), dao);
        updateOptionsValue(APPLICATION_PREFIX + "activatereceiversearch", preferences.getBoolean("activate_receiver_search", false), dao);
        updateOptionsValue(APPLICATION_PREFIX + "activatecategorysearch", preferences.getBoolean("activate_category_search", false), dao);
        updateOptionsValue(APPLICATION_PREFIX + "activateprojectsearch", preferences.getBoolean("activate_project_search", false), dao);

        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "lastusedaccountid", LAST_USED_ACCOUNT_ID, 0, preferences, dao);
        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "lastusedcategoryid", "last_used_category_id", 0, preferences, dao);
        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "lastusedtransferaccountid", "last_used_transfer_account_id", 0, preferences, dao);
        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "lastusedprojectid", "last_used_project_id", 0, preferences, dao);

        //Export options
        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "exportdecimalseparator", EXPORT_DECIMAL_SEPARATOR, null, preferences, dao);
        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "exportgroupseparator", EXPORT_GROUP_SEPARATOR, null, preferences, dao);
        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "exportdateformat", EXPORT_DATE_FORMAT, null, preferences, dao);
        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "fieldsorder", EXPORT_FIELDS_ORDER, null, preferences, dao);

        //AppCenter
        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "crashesenabled", "crash_reports_enabled", true, preferences, dao);
        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "crashesautosend", "crash_reports_auto_send", false, preferences, dao);
        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "analyticsenabled", "analytics_enabled", true, preferences, dao);

        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "fillsplitfromreceipt", FILL_SPLIT_FROM_RECEIPT, false, preferences, dao);
        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "fnslklogin", FNS_LK_LOGIN, "", preferences, dao);
        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "fnslkpassword", FNS_LK_PASSWORD, "", preferences, dao);

        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "showtransactiontime", SHOW_TRANSACTION_TIME, false, preferences, dao);
        updateOrRemoveOptionsValue(APPLICATION_PREFIX + "resetdatabasesettings", RESET_DATABASE_SETTINGS, "", preferences, dao);
        if (preferences.contains(AUTO_FILLING_FIELDS)) {
            String[] values = preferences.getString(AUTO_FILLING_FIELDS, "").split(",");
            for (int i = 0; i < values.length; ++i) {
                values[i] = values[i] + "=True";
            }
            updateOptionsValue(APPLICATION_PREFIX + "autofillingfields", TextUtils.join("&", values), dao);
        } else
            removeOptionsValue(APPLICATION_PREFIX + "autofillingfields", dao);

        String language = preferences.getString("app_language", null);
        if (!StringUtils.isEmpty(language) && !language.equals("System")) {
            updateOptionsValue(APPLICATION_PREFIX + "currentlanguage", language, dao);
        } else {
            removeOptionsValue(APPLICATION_PREFIX + "currentlanguage", dao);
        }
        //Accounts order
        String order = preferences.getString(ACCOUNTS_ORDER, "");
        if (!StringUtils.isEmpty(order)) {
            int index = 0;
            List<String> res = new ArrayList<>();
            for (String val : order.split(",")) {
                res.add(index++ + "=" + val);
            }
            order = TextUtils.join("&", res);
            updateOptionsValue(APPLICATION_PREFIX + "accountsorder", order, dao);
        } else {
            removeOptionsValue(APPLICATION_PREFIX + "accountsorder", dao);
        }
        //Reports
        backupStandardReportSettings(context, dao);
        backupCustomReportSettings(context, dao);
        //Transaction fields order
        backupTransactionFieldsOrder(context, dao);
        //Containers
        backupContainers(context, dao);
    }

    private static void updateOrRemoveOptionsValue(String externalName, String internalName, String defaultValue, SharedPreferences preferences, OptionDao dao) {
        if (preferences.contains(internalName)) {
            updateOptionsValue(externalName, preferences.getString(internalName, defaultValue), dao);
        } else {
            removeOptionsValue(externalName, dao);
        }
    }

    private static void updateOrRemoveOptionsValue(String externalName, String internalName, int defaultValue, SharedPreferences preferences, OptionDao dao) {
        if (preferences.contains(internalName)) {
            updateOptionsValue(externalName, Integer.toString(preferences.getInt(internalName, defaultValue)), dao);
        } else {
            removeOptionsValue(externalName, dao);
        }
    }

    private static void updateOrRemoveOptionsValue(String externalName, String internalName, boolean defaultValue, SharedPreferences preferences, OptionDao dao) {
        if (preferences.contains(internalName)) {
            updateOptionsValue(externalName, Boolean.toString(preferences.getBoolean(internalName, defaultValue)), dao);
        } else {
            removeOptionsValue(externalName, dao);
        }
    }

    private static void updateOptionsValue(String name, boolean value, OptionDao dao) {
        updateOptionsValue(name, Boolean.toString(value), dao);
    }

    private static void updateOptionsValue(String name, String value, OptionDao dao) {
        Option option = dao.find(name);
        if (option == null) {
            option = new Option(name, value);
            dao.add(option);
        } else {
            option.setValue(value);
            dao.update(option);
        }
    }

    private static void removeOptionsValue(String name, OptionDao dao) {
        Option entity = dao.find(name);
        if (entity != null) {
            dao.remove(entity);
        }
    }

    public static void reorderAccountList(List<Account> list, Context context) {
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        String order_value = sharedPreferences.getString(PreferencesHelper.ACCOUNTS_ORDER, "");
        if (!StringUtils.isEmpty(order_value)) {
            List<String> itemsList = new ArrayList<>(Arrays.asList(order_value.split(",")));
            if (!itemsList.isEmpty()) {
                int i = 0;
                boolean changed = false;
                while (i < itemsList.size()) {
                    Account account = null;
                    for (int j = 0; j < list.size(); ++j) {
                        if (!StringUtils.textChanged(Integer.toString(list.get(j).getId()), itemsList.get(i))) {
                            account = list.get(j);
                            break;
                        }
                    }
                    if (account != null) {
                        list.remove(account);
                        list.add(i, account);
                        ++i;
                    } else {
                        itemsList.remove(i);
                        changed = true;
                    }
                }
                if (changed) {
                    sharedPreferences.edit().putString(PreferencesHelper.ACCOUNTS_ORDER, TextUtils.join(",", itemsList)).apply();
                }
            }
        }
        //Removing hidden accounts
        boolean showClosedAccounts = sharedPreferences.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true);
        if (!showClosedAccounts) {
            int i = 0;
            while (i < list.size()) {
                if (!list.get(i).isOpen()) {
                    list.remove(i);
                } else {
                    ++i;
                }
            }
        }
    }

    @SuppressLint("VisibleForTests")
    public static void configureAnalytics(Context context) {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        boolean analyticsEnabled = preferences.getBoolean("analytics_enabled", true);
        boolean crashReportsEnabled = preferences.getBoolean("crash_reports_enabled", true);
        boolean autoSend = preferences.getBoolean("crash_reports_auto_send", false);
        // AppCenter
        Analytics.setEnabled(analyticsEnabled);
        Crashes.setEnabled(crashReportsEnabled);
        if (autoSend) {
            Crashes.notifyUserConfirmation(Crashes.ALWAYS_SEND);
        } else {
            context.getSharedPreferences("AppCenter", Context.MODE_PRIVATE).edit().remove(Crashes.PREF_KEY_ALWAYS_SEND).apply();
        }
        // HMS
        if (GlobalEnvSetting.isHms()) {
            HiAnalytics.getInstance(context).setAnalyticsEnabled(analyticsEnabled);
            AGConnectCrash.getInstance().enableCrashCollection(crashReportsEnabled);
        }
    }

    private static void backupStandardReportSettings(Context context, OptionDao dao) {
        File prefsDir = new File(context.getApplicationInfo().dataDir, "shared_prefs");
        if (prefsDir.exists() && prefsDir.isDirectory()) {
            String[] list = prefsDir.list();
            if (list == null)
                return;
            for (String prefsFileName : list) {
                prefsFileName = prefsFileName.substring(0, prefsFileName.lastIndexOf(".xml") - 1);
                if (prefsFileName.startsWith("Report_") && prefsFileName.endsWith("_Default")) {
                    SharedPreferences customReportPrefs = context.getSharedPreferences(prefsFileName, Context.MODE_PRIVATE);
                    if (customReportPrefs.getAll().isEmpty())
                        continue;

                    StringBuilder configBuilder = new StringBuilder("<?xml version=\"1.0\" encoding=\"utf-16\"?>\n" +
                            "<ArrayOfContainerValue xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
                    backupCustomReportPreferences(customReportPrefs, configBuilder);
                    configBuilder.append("</ArrayOfContainerValue>");
                    //Сохраняем параметры конректного отчета
                    String containerName = "container_" + prefsFileName.toLowerCase();
                    Option reportOptions = dao.find(containerName);
                    if (reportOptions == null) {
                        reportOptions = new Option();
                        reportOptions.setName(containerName);
                    }
                    reportOptions.setValue(configBuilder.toString());
                    if (reportOptions.getId() == 0) {
                        dao.add(reportOptions);
                    } else {
                        dao.update(reportOptions);
                    }
                }
            }
        }
    }

    private static void backupCustomReportSettings(Context context, OptionDao dao) {
        SharedPreferences preferences = context.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE);
        Option reports = dao.find("customreports");
        if (!preferences.getAll().isEmpty()) {
            if (reports == null) {
                reports = new Option();
                reports.setName("customreports");
            }
            //
            int count = preferences.getInt("Count", 0);
            StringBuilder builder = new StringBuilder("<?xml version=\"1.0\" encoding=\"utf-16\"?>" +
                    "<ArrayOfReportInfo xmlns:i=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns=\"http://schemas.datacontract.org/2004/07/MoneyWallet.Reports.Model\">");
            for (int i = 0; i < count; ++i) {
                String reportType = preferences.getString("Class" + i, "");
                if (StringUtils.isEmpty(reportType))
                    continue;
                reportType = getReportExternalClassName(reportType);
                if (StringUtils.isEmpty(reportType))
                    continue;
                String configName = preferences.getString("ConfigName" + i, "");
                String description = preferences.getString("Description" + i, "");
                String reportName = preferences.getString("Name" + i, "");
                builder
                        .append("<ReportInfo>")
                        .append("<ConfigName>")
                        .append(configName)
                        .append("</ConfigName>");
                if (!StringUtils.isEmpty(description)) {
                    builder
                            .append("<Description>")
                            .append(description)
                            .append("</Description>");
                }
                builder
                        .append("<IsCustomReport>true</IsCustomReport>")
                        .append("<Name>")
                        .append(reportName)
                        .append("</Name>")
                        .append("<ReportType>")
                        .append(reportType)
                        .append("</ReportType>")
                        .append("</ReportInfo>");
                //Записываем параметры конкретного отчета
                StringBuilder configBuilder = new StringBuilder("<?xml version=\"1.0\" encoding=\"utf-16\"?>\n" +
                        "<ArrayOfContainerValue xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
                SharedPreferences customReportPrefs = context.getSharedPreferences(
                        String.format(
                                "Report_%s_%s",
                                preferences.getString("Class" + i, ""),
                                configName),
                        Context.MODE_PRIVATE);
                backupCustomReportPreferences(customReportPrefs, configBuilder);
                configBuilder.append("</ArrayOfContainerValue>");
                //Сохраняем параметры конректного отчета
                if (StringUtils.isEmpty(configName))
                    continue;
                String containerName = String.format("container_report_%s_%s", reportType.toLowerCase(), configName.toLowerCase());
                Option reportOptions = dao.find(containerName);
                if (reportOptions == null) {
                    reportOptions = new Option();
                    reportOptions.setName(containerName);
                }
                reportOptions.setValue(configBuilder.toString());
                if (reportOptions.getId() == 0) {
                    dao.add(reportOptions);
                } else {
                    dao.update(reportOptions);
                }

            }
            builder.append("</ArrayOfReportInfo>");
            //
            if (count > 0) {
                reports.setValue(builder.toString());
                if (reports.getId() == 0) {
                    dao.add(reports);
                } else {
                    dao.update(reports);
                }
            } else if (reports.getId() > 0) {
                dao.remove(reports);
            }
        } else if (reports != null) {
            dao.remove(reports);
        }
    }

    private static void backupCustomReportPreferences(SharedPreferences preferences, StringBuilder builder) {
        ReportConfiguration cfg = new ReportConfiguration(preferences);
        if (preferences.contains(ReportConfiguration.DateRangeName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.DateRangeName,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;&lt;ReportDateRange&gt;" +
                            cfg.getDateRange(ReportDateRange.Months3).name() +
                            "&lt;/ReportDateRange&gt;",
                    "MoneyWallet.Reports.ReportDateRange");
        }
        if (preferences.contains(ReportConfiguration.DateRangeStartName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.DateRangeStartName,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;&lt;dateTime&gt;" +
                            preferences.getString(ReportConfiguration.DateRangeStartName, "") +
                            "&lt;/dateTime&gt;",
                    "System.DateTime");
        }
        if (preferences.contains(ReportConfiguration.DateRangeEndName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.DateRangeEndName,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;&lt;dateTime&gt;" +
                            preferences.getString(ReportConfiguration.DateRangeEndName, "") +
                            "&lt;/dateTime&gt;",
                    "System.DateTime");
        }
        if (preferences.contains(ReportConfiguration.AccountsName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.AccountsName,
                    intArray(cfg.getAccounts()),
                    "System.Int32[]");
        }
        if (preferences.contains(ReportConfiguration.CurrencyIdName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.CurrencyIdName,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                            "&lt;int&gt;" + cfg.getCurrencyId() + "&lt;/int&gt;",
                    "System.Int32");
        }
        if (preferences.contains(ReportConfiguration.ReportFrequencyName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.ReportFrequencyName,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                            "&lt;DatePeriodType&gt;" +
                            cfg.reportFrequency(ReportFrequency.Month).name() +
                            "&lt;/DatePeriodType&gt;",
                    "System.Int32");
        }
        if (preferences.contains(ReportConfiguration.CategoriesName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.CategoriesName,
                    intArray(cfg.getCategories()),
                    "System.Int32[]");
        }
        if (preferences.contains(ReportConfiguration.ReceiversName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.ReceiversName,
                    intArray(cfg.getReceivers()),
                    "System.Int32[]");
        }
        if (preferences.contains(ReportConfiguration.ProjectsName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.ProjectsName,
                    intArray(cfg.getProjects()),
                    "System.Int32[]");
        }
        if (preferences.contains(ReportConfiguration.TagsName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.TagsName,
                    intArray(cfg.getTags()),
                    "System.Int32[]");
        }
        if (preferences.contains(ReportConfiguration.AccountIdName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.AccountIdName,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                            "&lt;int&gt;" + cfg.getAccountId() + "&lt;/int&gt;",
                    "System.Int32");
        }
        if (preferences.contains(ReportConfiguration.IncludeEmptyCategoryName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.IncludeEmptyCategoryName,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                            "&lt;boolean&gt;" + (cfg.considerEmptyCategory() ? "true" : "false") + "&lt;/boolean&gt;",
                    "System.Boolean");
        }
        if (preferences.contains(ReportConfiguration.IncludeEmptyProjectName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.IncludeEmptyProjectName,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                            "&lt;boolean&gt;" + (cfg.considerEmptyProject() ? "true" : "false") + "&lt;/boolean&gt;",
                    "System.Boolean");
        }
        if (preferences.contains(ReportConfiguration.WithoutTagsName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.WithoutTagsName,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                            "&lt;boolean&gt;" + (cfg.considerEmptyProject() ? "true" : "false") + "&lt;/boolean&gt;",
                    "System.Boolean");
        }
        if (preferences.contains(ReportConfiguration.IncludeEmptyReceiverName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.IncludeEmptyReceiverName,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                            "&lt;boolean&gt;" + (cfg.considerEmptyReceiver() ? "true" : "false") + "&lt;/boolean&gt;",
                    "System.Boolean");
        }
        if (preferences.contains(ReportConfiguration.ConfirmStatusName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.ConfirmStatusName,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                            "&lt;TransactionConfirmStatus&gt;" +
                            cfg.confirmation().name() +
                            "&lt;/TransactionConfirmStatus&gt;",
                    "MoneyWallet.Reports.TransactionConfirmStatus");
        }
        if (preferences.contains(ReportConfiguration.IncludeSubcategoriesName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.IncludeSubcategoriesName,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                            "&lt;boolean&gt;" + (cfg.includeSubcategories() ? "true" : "false") + "&lt;/boolean&gt;",
                    "System.Boolean");
        }
        if (preferences.contains(ReportConfiguration.SplitCategoriesName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.SplitCategoriesName,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                            "&lt;boolean&gt;" + (cfg.splitCategories() ? "true" : "false") + "&lt;/boolean&gt;",
                    "System.Boolean");
        }
        if (preferences.contains(ReportConfiguration.SplitProjectsName)) {
            fillContainer(
                    builder,
                    ReportConfiguration.SplitProjectsName,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                            "&lt;boolean&gt;" + (cfg.splitProjects() ? "true" : "false") + "&lt;/boolean&gt;",
                    "System.Boolean");
        }
    }

    private static void backupTransactionFieldsOrder(Context context, OptionDao dao) {
        SharedPreferences preferences = context.getSharedPreferences(TRANSACTION_FIELDS_ORDER_CONTAINER, Context.MODE_PRIVATE);
        Option fieldsOrder = dao.find("container_transactiobeditfieldsorder");
        Map<String, ?> all = preferences.getAll();
        int count = all.size();
        if (count > 0) {
            if (fieldsOrder == null) {
                fieldsOrder = new Option();
                fieldsOrder.setName("container_transactiobeditfieldsorder");
            }
            //
            StringBuilder builder = new StringBuilder("<?xml version=\"1.0\" encoding=\"utf-16\"?>" +
                    "<ArrayOfContainerValue xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">");
            for (String fieldName : all.keySet()) {
                fillContainer(
                        builder,
                        fieldName,
                        "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                                "&lt;int&gt;" + preferences.getInt(fieldName, 0) + "&lt;/int&gt;",
                        "System.Int32");
            }
            builder.append("</ArrayOfContainerValue>");
            //
            fieldsOrder.setValue(builder.toString());
            if (fieldsOrder.getId() == 0) {
                dao.add(fieldsOrder);
            } else {
                dao.update(fieldsOrder);
            }
        } else if (fieldsOrder != null) {
            dao.remove(fieldsOrder);
        }
    }

    private static void fillContainer(StringBuilder builder, String name, String value, String type) {
        builder.append("<ContainerValue>")
                .append(tagValue("Name", name))
                .append(tagValue("Value", value))
                .append(tagValue("ValueType", type))
                .append("</ContainerValue>");
    }

    private static String tagValue(String tagName, String value) {
        return String.format("<%s>%s</%s>", tagName, value, tagName);
    }

    private static String intArray(int[] values) {
        StringBuilder sb = new StringBuilder();
        sb.append("&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;")
                .append("&lt;ArrayOfInt xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\"&gt;");
        for (int id : values) {
            sb.append("&lt;int&gt;")
                    .append(id)
                    .append("&lt;/int&gt;");
        }
        sb.append("&lt;/ArrayOfInt&gt;");
        return sb.toString();
    }

    private static void backupContainers(Context context, OptionDao dao) {
        List<String> containers = new ArrayList<>();
        Option option = dao.find("containers");

        //Transaction fields order
        SharedPreferences fieldsOrderPrefs = context.getSharedPreferences(TRANSACTION_FIELDS_ORDER_CONTAINER, Context.MODE_PRIVATE);
        if (!fieldsOrderPrefs.getAll().isEmpty()) {
            containers.add("TransactiobEditFieldsOrder");
        }
        //Standard reports
        File prefsDir = new File(context.getApplicationInfo().dataDir, "shared_prefs");
        if (prefsDir.exists() && prefsDir.isDirectory()) {
            String[] list = prefsDir.list();
            if (list != null) {
                for (String prefsFileName : list) {
                    prefsFileName = prefsFileName.substring(0, prefsFileName.lastIndexOf(".xml") - 1);
                    if (prefsFileName.startsWith("Report_") && prefsFileName.endsWith("_Default")) {
                        containers.add(prefsFileName);
                    }
                }
            }
        }
        //Custom reports
        SharedPreferences customReportsPrefs = context.getSharedPreferences(PreferencesHelper.CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE);
        for (int i = 0; i < customReportsPrefs.getInt("Count", 0); ++i) {
            String reportType = customReportsPrefs.getString("Class" + i, "");
            reportType = getReportExternalClassName(reportType);
            if (StringUtils.isEmpty(reportType))
                continue;
            String customReportContainer = "Report_" + reportType + "_" + customReportsPrefs.getString("ConfigName" + i, "");
            containers.add(customReportContainer);
        }
        if (!containers.isEmpty()) {
            if (option == null) {
                option = new Option("containers", TextUtils.join(",", containers));
                dao.add(option);
            } else {
                option.setValue(TextUtils.join(",", containers));
                dao.update(option);
            }
        } else if (option != null) {
            dao.remove(option);
        }
    }
}
