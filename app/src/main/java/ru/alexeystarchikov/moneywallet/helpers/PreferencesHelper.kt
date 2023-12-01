package ru.alexeystarchikov.moneywallet.helpers

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.edit
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import androidx.sqlite.db.SupportSQLiteDatabase
import com.microsoft.appcenter.analytics.Analytics
import com.microsoft.appcenter.crashes.Crashes
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import org.xml.sax.InputSource
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.Encryption.decrypt
import ru.alexeystarchikov.moneywallet.Encryption.encrypt
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.*
import ru.alexeystarchikov.moneywallet.Reports.models.ConfirmStatus
import ru.alexeystarchikov.moneywallet.Reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.Reports.models.ReportFrequency
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.OptionDao
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.domain.PurchaseStatus
import ru.alexeystarchikov.moneywallet.models.Option
import ru.alexeystarchikov.moneywallet.preferences.ShortcutsHelper
import java.io.File
import java.io.StringReader
import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.*
import javax.xml.parsers.DocumentBuilderFactory

object PreferencesHelper {
    private const val PREFS_VERSION = "prefs_version"
    const val PRO_VERSION = "pro_version"
    const val PRO_VERSION_HMS = "pro_version_hms"
    const val PRO_VERSION_AVAILABILITY = "has_pro_version"
    const val PRO_VERSION_LAST_CHECK = "pro_version_last_check"
    const val APP_THEME = "app_theme"
    const val APP_LANGUAGE = "app_language"
    private const val VIEW_GROUPS_OF_ACCOUNTS = "view_groups_of_accounts"
    const val LAST_USED_ACCOUNT_ID = "last_used_account_id"
    const val FILL_SPLIT_FROM_RECEIPT = "scan_fill_split"
    const val ACCOUNTS_ORDER = "accounts_order"
    const val SHOW_CLOSED_ACCOUNTS = "show_closed_accounts"
    const val USE_LOCATION_BY_DEFAULT = "default_location_usage"
    const val SHOW_TRANSACTION_TIME = "show_transaction_time"
    private const val RESET_DATABASE_SETTINGS = "clear_database"
    const val AUTO_FILLING_FIELDS = "auto_filling_fields"
    const val PRESERVE_DECIMALS = "preserve_decimals"
    private const val APP_EXIT_CONFIRMATION = "app_exit_confirmation"
    const val SCHEDULE_EXECUTION_CONFIRMATION = "schedule_execution_confirmation"
    const val TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION =
        "transaction_changes_cancellation_confirmation"
    const val DATABASE_AUTO_BACKUP = "auto_backup"
    const val DATABASE_AUTO_BACKUP_PERIOD = "auto_backup_period"
    const val PASSWORD_PIN_VALUE = "password_pin_value"
    const val PASSWORD_PROTECTION = "password_protection"
    const val BIOMETRICS_PROTECTION = "security_biometrics"
    const val PROTECT_QUICK_INPUT = "protect_quick_input"
    const val LOCK_IN_BACKGROUND = "lock_in_background"
    private const val EXPORT_DECIMAL_SEPARATOR = "export_decimal_separator"
    private const val EXPORT_GROUP_SEPARATOR = "export_group_separator"
    private const val EXPORT_DATE_FORMAT = "export_date_format"
    const val EXPORT_FIELDS_ORDER = "export_fields_order"
    const val SHARED_DATA_ENABLED = "shared_data_enabled"
    const val SHARED_DATA_SUBSCRIBERS = "shared_data_subscribers"
    const val SHARED_DATA_DEVICE_NAME = "shared_data_device_name"
    const val TRANSACTION_DATE_FORMAT = "transaction_date_format"
    const val FNS_LK_LOGIN = "fns_lk_login"
    const val FNS_LK_PASSWORD = "fns_lk_password"
    const val TRANSACTION_AUTO_FILL = "transactionautofill"
    const val TRANSACTION_AUTO_CORRECT_AMOUNT = "auto_correct_amount"
    const val SYNC_ENABLED = "sync_enabled"
    const val AUTO_SYNC = "auto_sync"
    const val AUTO_SYNC_PERIOD = "auto_sync_period"
    const val AUTO_SYNC_WIFI_ONLY = "auto_sync_wifi_only"
    private const val SYNC_SHOW_RESULTS = "sync_show_results"
    private const val SYNC_SHOW_WITH_RESULTS_ONLY = "sync_show_notifications_with_results_only"
    private const val NEED_RELOAD_KEY = BuildConfig.APPLICATION_ID + "_needReload"
    const val AUTO_GENERATE_TRANSACTION_NUMBER = "auto_generate_transaction_number"
    const val AUTORUN_DATABASE_CHECK = "autorun_database_check"
    const val SHOW_YEARLY_VALUES_ON_DASHBOARD = "yearly_values_on_dashboard"
    const val BUDGETS_ORDER = "budgets_order"
    const val APP_EXTENDED_PREFERENCES = "application_extended_preferences"
    const val ACTIVATE_RECEIVER_SEARCH = "activate_receiver_search"
    const val ACTIVATE_CATEGORY_SEARCH = "activate_category_search"
    const val ACTIVATE_PROJECT_SEARCH = "activate_project_search"
    const val USE_CONTACTS = "use_contacts"
    const val QRCODE_SCAN_ICON_VISIBLE = "qrcode_scan_icon_visible"
    const val CRASH_REPORTS_ENABLED = "crash_reports_enabled"
    const val CRASH_REPORTS_AUTO_SEND = "crash_reports_auto_send"
    const val ANALYTICS_ENABLED = "analytics_enabled"

    //Containers
    const val CUSTOM_REPORTS_CONTAINER = "CustomReports"
    const val TRANSACTION_FIELDS_ORDER_CONTAINER = "TransactionFieldsOrder"

    @SuppressLint("HardwareIds")
    fun fillDefaultValues(context: Context, database: MoneyWalletDatabase) {
        PreferenceManager.setDefaultValues(context, R.xml.preferences_security, false)
        PreferenceManager.setDefaultValues(context, R.xml.preferences_application, false)
        PreferenceManager.setDefaultValues(context, R.xml.preferences_transactions, false)
        PreferenceManager.setDefaultValues(context, R.xml.preferences_database, false)
        PreferenceManager.setDefaultValues(context, R.xml.preferences_shared_data, false)
        PreferenceManager.setDefaultValues(context, R.xml.preferences_analytics, false)
        PreferenceManager.setDefaultValues(context, R.xml.preferences_synchronization, false)
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
        if (sharedPreferences.getString(SHARED_DATA_DEVICE_NAME, null).isNullOrBlank()) {
            sharedPreferences.edit {
                putString(
                    SHARED_DATA_DEVICE_NAME,
                    Settings.Secure.getString(
                        context.contentResolver,
                        Settings.Secure.ANDROID_ID
                    )
                )
            }
        }

        //Updating preferences
        val version = sharedPreferences.getInt(PREFS_VERSION, 0)
        if (version < 1) {
            val reportPrefs =
                context.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE)
            val editor = reportPrefs.edit()
            for (i in 0 until reportPrefs.getInt("Count", 0)) {
                var className = reportPrefs.getString("Class$i", "")
                if (!className!!.endsWith("ReportViewModel")) {
                    val idx = className.lastIndexOf("ViewModel")
                    className = className.substring(0, idx) + "ReportViewModel"
                    editor.putString("Class$i", className)
                }
            }
            editor.apply()
        }
        if (version < 2) {
            val reportPrefs =
                context.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE)
            val editor = reportPrefs.edit()
            for (i in 0 until reportPrefs.getInt("Count", 0)) {
                var className = reportPrefs.getString("Class$i", "") ?: ""
                className = className
                    .replace(".Reports.ReportViewModels.", ".Reports.ViewModels.")
                    .replace("ReportReportViewModel", "ReportViewModel")
                editor.putString("Class$i", className)
            }
            editor.apply()
        }
        if (version < 3) {
            val mDayIncome = BigDecimal.valueOf(
                sharedPreferences.getLong("review_day_income_val", 0),
                sharedPreferences.getInt("review_day_income_scale", 0)
            )
            val mDayExpense = BigDecimal.valueOf(
                sharedPreferences.getLong("review_day_expense_val", 0),
                sharedPreferences.getInt("review_day_expense_scale", 0)
            )
            val mWeekIncome = BigDecimal.valueOf(
                sharedPreferences.getLong("review_week_income_val", 0),
                sharedPreferences.getInt("review_week_income_scale", 0)
            )
            val mWeekExpense = BigDecimal.valueOf(
                sharedPreferences.getLong("review_week_expense_val", 0),
                sharedPreferences.getInt("review_week_expense_scale", 0)
            )
            val mMonthIncome = BigDecimal.valueOf(
                sharedPreferences.getLong("review_month_income_val", 0),
                sharedPreferences.getInt("review_month_income_scale", 0)
            )
            val mMonthExpense = BigDecimal.valueOf(
                sharedPreferences.getLong("review_month_expense_val", 0),
                sharedPreferences.getInt("review_month_expense_scale", 0)
            )
            val mTotalBalance = BigDecimal.valueOf(
                sharedPreferences.getLong("review_total_balance_val", 0),
                sharedPreferences.getInt("review_total_balance_scale", 0)
            )
            sharedPreferences.edit {
                remove("review_day_income_val")
                remove("review_day_income_scale")
                remove("review_day_expense_val")
                remove("review_day_expense_scale")
                remove("review_week_income_val")
                remove("review_week_income_scale")
                remove("review_week_expense_val")
                remove("review_week_expense_scale")
                remove("review_month_income_val")
                remove("review_month_income_scale")
                remove("review_month_expense_val")
                remove("review_month_expense_scale")
                remove("review_total_balance_val")
                remove("review_total_balance_scale")
                putString("review_day_income", mDayIncome.toString())
                putString("review_day_expense", mDayExpense.toString())
                putString("review_week_income", mWeekIncome.toString())
                putString("review_week_expense", mWeekExpense.toString())
                putString("review_month_income", mMonthIncome.toString())
                putString("review_month_expense", mMonthExpense.toString())
                putString("review_total_balance", mTotalBalance.toString())
            }
        }
        if (version < 4) {
            val reportPrefs =
                context.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE)
            val editor = reportPrefs.edit()
            for (i in 0 until reportPrefs.getInt("Count", 0)) {
                var className = reportPrefs.getString("Class$i", "")
                if (!className!!.endsWith(".AccountBalanceViewModel")) {
                    className = className.replace(
                        ".AccountBalanceViewModel",
                        ".AccountBalanceReportViewModel"
                    )
                    editor.putString("Class$i", className)
                }
            }
            editor.apply()
        }
        if (version < 5) {
            // Fixing some report rename
            val reportPrefs =
                context.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE)
            val editor = reportPrefs.edit()
            for (i in 0 until reportPrefs.getInt("Count", 0)) {
                var className = reportPrefs.getString("Class$i", "")
                if (className!!.endsWith("ReportReportViewModel")) {
                    val idx = className.lastIndexOf("ReportReportViewModel")
                    className = className.substring(0, idx) + "ReportViewModel"
                    editor.putString("Class$i", className)
                }
            }
            editor.apply()
        }
        if (version < 6) {
            val enabled = sharedPreferences.getBoolean("sync_enabled", false)
            val subscribers = sharedPreferences.getString("sync_subscribers", "")
            val deviceName = sharedPreferences.getString("sync_device_name", "")
            sharedPreferences.edit {
                remove("sync_enabled")
                remove("sync_subscribers")
                remove("sync_device_name")
                putBoolean(SHARED_DATA_ENABLED, enabled)
                putString(SHARED_DATA_SUBSCRIBERS, subscribers)
                putString(SHARED_DATA_DEVICE_NAME, deviceName)
            }
        }
        if (version < 7) {
            val oneDrivePrefs = context.getSharedPreferences(
                "ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper",
                Context.MODE_PRIVATE
            )
            if (!sharedPreferences.getString(SHARED_DATA_DEVICE_NAME, "").isNullOrBlank() &&
                !oneDrivePrefs.getBoolean("Registered", false) &&
                sharedPreferences.getBoolean(SHARED_DATA_ENABLED, false)
            ) {
                oneDrivePrefs.edit { putBoolean("Registered", true) }
            }
        }
        if (version < 8) {
            val oneDrivePrefs = context.getSharedPreferences(
                "ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper",
                Context.MODE_PRIVATE
            )
            val oneDrivePrefs1 = context.getSharedPreferences(
                "ru.alexeystarchikov.moneywallet.cloud.OneDriveClientWrapper",
                Context.MODE_PRIVATE
            )
            if (oneDrivePrefs.contains("DeviceName"))
                oneDrivePrefs1.edit {
                    putString("DeviceName", oneDrivePrefs.getString("DeviceName", ""))
                }
            if (oneDrivePrefs.contains("Registered"))
                oneDrivePrefs1.edit {
                    putBoolean("Registered", oneDrivePrefs.getBoolean("Registered", false))
                }
            oneDrivePrefs.edit { clear() }
        }
        if (version < 9) {
            // Making any call to force database migration
            database.idReferenceDao.get("", 0)

            try {
                PreferenceMigration9.migrate(database, sharedPreferences, context)
            } catch (ex: Exception) {
                CrashesHelper.logError(ex, "Prefs migration 9")
            }
        }
        if (version < 10) {
            //Reports
            val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
            if (prefsDir.exists() && prefsDir.isDirectory) {
                (prefsDir.list() ?: emptyArray())
                    .filter { it.startsWith("Report_") }
                    .map { it.replace(".xml", "") }
                    .forEach { prefsFileName ->
                        val reportPrefs =
                            context.getSharedPreferences(prefsFileName, Context.MODE_PRIVATE)
                        try {
                            PreferenceMigration9.migrate(database, reportPrefs, context)
                        } catch (ex: Exception) {
                            val file = File(prefsDir, "$prefsFileName.xml")
                            CrashesHelper.logError(
                                ex,
                                mutableMapOf("source" to "Prefs migration 9: prefsFileName"),
                                ErrorAttachmentLog.attachmentWithText(
                                    file.readText(),
                                    "$prefsFileName.xml"
                                )
                            )
                        }
                    }
            }
        }
        if (version < 11 && Locale.getDefault().language.lowercase()
                .contains("ru") && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1
        ) {
            ShortcutsHelper.installQrCodeScanShortcut(context)
        }
        if (version < 12) {
            // Need to update report range for Custom and AllTime values:
            //  DateRangeType: add 1 for values >= 5
            val reportPrefs =
                context.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE)
            for (i in 0 until reportPrefs.getInt("Count", 0)) {
                val className = reportPrefs.getString("Class$i", "")
                val configName = reportPrefs.getString("ConfigName$i", "")
                val prefs = context.getSharedPreferences(
                    String.format(
                        "Report_%s_%s",
                        className,
                        configName
                    ),
                    Context.MODE_PRIVATE
                )
                if (prefs.contains(ReportConfiguration.DateRangeName)) {
                    val value = prefs.getInt(ReportConfiguration.DateRangeName, 0)
                    if (value >= 5)
                        prefs.edit {
                            putInt(ReportConfiguration.DateRangeName, value + 1)
                        }
                }
            }
        }
        if (version < 13) {
            // Need to update report frequency: replace FiscalYear with Year
            //   value >= 4 replace with 3
            val reportPrefs =
                context.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE)
            for (i in 0 until reportPrefs.getInt("Count", 0)) {
                val className = reportPrefs.getString("Class$i", "")
                val configName = reportPrefs.getString("ConfigName$i", "")
                val prefs = context.getSharedPreferences(
                    String.format(
                        "Report_%s_%s",
                        className,
                        configName
                    ),
                    Context.MODE_PRIVATE
                )
                if (prefs.contains(ReportConfiguration.ReportFrequencyName)) {
                    val value = prefs.getInt(ReportConfiguration.ReportFrequencyName, 0)
                    if (value >= 5)
                        prefs.edit {
                            putInt(ReportConfiguration.ReportFrequencyName, 4)
                        }
                }
            }
        }
        if (version < 14) {
            // Need to update report date range: update AllTheTime value
            //   value 7 replace with 6
            val reportPrefs =
                context.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE)
            for (i in 0 until reportPrefs.getInt("Count", 0)) {
                val className = reportPrefs.getString("Class$i", "")
                val configName = reportPrefs.getString("ConfigName$i", "")
                val prefs = context.getSharedPreferences(
                    String.format(
                        "Report_%s_%s",
                        className,
                        configName
                    ),
                    Context.MODE_PRIVATE
                )
                if (prefs.contains(ReportConfiguration.DateRangeName)) {
                    val value = prefs.getInt(ReportConfiguration.DateRangeName, 0)
                    if (value >= 6)
                        prefs.edit {
                            putInt(ReportConfiguration.DateRangeName, value - 1)
                        }
                }
            }
        }
        sharedPreferences.edit { putInt(PREFS_VERSION, 14) }
    }

    fun readyToRestore(context: Context) {
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
        sharedPreferences?.edit { putBoolean(NEED_RELOAD_KEY, true) }
    }

    fun isReadyToRestore(context: Context): Boolean {
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
        return sharedPreferences?.getBoolean(NEED_RELOAD_KEY, false) ?: false
    }

    fun restoreDone(context: Context) {
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
        sharedPreferences?.edit { remove(NEED_RELOAD_KEY) }
    }

    private const val APPLICATION_PREFIX = "application."
    private val TAG = PreferencesHelper::class.java.simpleName

    fun restoreValues(activity: Activity, options: List<Option>, database: SupportSQLiteDatabase) {
        //Removing custom reports
        activity.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE)
            .edit { clear() }

        //Removing report preferences
        val prefsDir = File(activity.applicationInfo.dataDir, "shared_prefs")
        if (prefsDir.exists() && prefsDir.isDirectory) {
            val list = prefsDir.list()
            if (list != null) {
                for (reportPrefName in list) {
                    if (reportPrefName.startsWith("Report")) {
                        val reportPrefName1 = reportPrefName.replace(".xml", "")
                        val preferences =
                            activity.getSharedPreferences(reportPrefName1, Context.MODE_PRIVATE)
                        Log.d(TAG, reportPrefName1 + " size:" + preferences.all.size)
                        preferences.edit { clear() }
                    }
                }
            }
        }
        activity.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE)
            .edit { clear() }
        activity.getSharedPreferences(TRANSACTION_FIELDS_ORDER_CONTAINER, Context.MODE_PRIVATE)
            .edit { clear() }
        val preferences = PreferenceManager.getDefaultSharedPreferences(activity)
        val editor = preferences.edit()
        //        editor.clear();
        for ((_, name, value) in options) {
            when (name.lowercase(Locale.getDefault())) {
                APPLICATION_PREFIX + "theme" -> editor.putString(APP_THEME, value)
                APPLICATION_PREFIX + "currentlanguage" -> if (value != "System") {
                    editor.putString(APP_LANGUAGE, value)
                } else {
                    editor.remove(APP_LANGUAGE)
                }

                APPLICATION_PREFIX + "lastusedaccountid" -> editor.putUUID(
                    LAST_USED_ACCOUNT_ID,
                    value!!.toUUID()
                )

                APPLICATION_PREFIX + "lastusedcategoryid" -> editor.putUUID(
                    "last_used_category_id",
                    value!!.toUUID()
                )

                APPLICATION_PREFIX + "lastusedtransferaccountid" -> editor.putUUID(
                    "last_used_transfer_account_id",
                    value!!.toUUID()
                )

                APPLICATION_PREFIX + "lastusedprojectid" -> editor.putUUID(
                    "last_used_project_id",
                    value!!.toUUID()
                )

                APPLICATION_PREFIX + "accountsorder" -> {
                    editor.putString(ACCOUNTS_ORDER, value?.uppercase())
                }

                APPLICATION_PREFIX + "budgetsorder" -> {
                    editor.putString(BUDGETS_ORDER, value?.uppercase())
                }

                APPLICATION_PREFIX + "viewclosedaccount" -> editor.putBoolean(
                    SHOW_CLOSED_ACCOUNTS,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "activatereceiversearch" -> editor.putBoolean(
                    ACTIVATE_RECEIVER_SEARCH,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "activatecategorysearch" -> editor.putBoolean(
                    ACTIVATE_CATEGORY_SEARCH,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "activateprojectsearch" -> editor.putBoolean(
                    ACTIVATE_PROJECT_SEARCH,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "usecontacts" -> editor.putBoolean(
                    USE_CONTACTS,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "qrcodescanvisible" -> editor.putBoolean(
                    QRCODE_SCAN_ICON_VISIBLE,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "defaultlocationusage" -> editor.putBoolean(
                    USE_LOCATION_BY_DEFAULT,
                    java.lang.Boolean.parseBoolean(value)
                )

                "customreports" -> restoreCustomReports(activity, value!!, options, database)
                APPLICATION_PREFIX + "viewgroupsofaccounts" -> editor.putBoolean(
                    VIEW_GROUPS_OF_ACCOUNTS,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "fillsplitfromreceipt" -> editor.putBoolean(
                    FILL_SPLIT_FROM_RECEIPT,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "fnslklogin" -> editor.putString(FNS_LK_LOGIN, value)
                APPLICATION_PREFIX + "fnslkpassword" -> editor.putString(FNS_LK_PASSWORD, value)
                APPLICATION_PREFIX + "crashesenabled" -> editor.putBoolean(
                    CRASH_REPORTS_ENABLED,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "crashesautosend" -> editor.putBoolean(
                    CRASH_REPORTS_AUTO_SEND,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "analyticsenabled" -> editor.putBoolean(
                    ANALYTICS_ENABLED,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "showtransactiontime" -> editor.putBoolean(
                    SHOW_TRANSACTION_TIME,
                    java.lang.Boolean.parseBoolean(value)
                )

                "container_transactiobeditfieldsorder" -> restoreTransactionFieldsOrder(
                    activity,
                    value!!
                )

                APPLICATION_PREFIX + "resetdatabasesettings" -> editor.putString(
                    RESET_DATABASE_SETTINGS,
                    value
                )

                APPLICATION_PREFIX + "autofillingfields" -> if (!value.isNullOrBlank()) {
                    val ids = value
                        .split("&".toRegex())
                        .map { it.split("=".toRegex()) }
                        .filter { it.size > 1 && it.last() == "True" }
                        .map { it.first() }
                    editor.putString(AUTO_FILLING_FIELDS, ids.joinToString(","))
                }

                APPLICATION_PREFIX + "containers" -> restoreDefaultReports(
                    activity,
                    value,
                    options,
                    database
                )

                APPLICATION_PREFIX + "preservedecimals" -> editor.putBoolean(
                    PRESERVE_DECIMALS,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "appexitconfirmation" -> editor.putBoolean(
                    APP_EXIT_CONFIRMATION,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "scheduleexecuteconfirmation" -> editor.putBoolean(
                    SCHEDULE_EXECUTION_CONFIRMATION,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "transactionchangescancellationconfirmation" -> editor.putBoolean(
                    TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "transactiondateformat" -> editor.putString(
                    TRANSACTION_DATE_FORMAT,
                    value
                )

                APPLICATION_PREFIX + "passwordprotection" -> editor.putBoolean(
                    PASSWORD_PROTECTION,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "protectquickinput" -> editor.putBoolean(
                    PROTECT_QUICK_INPUT,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "lockinbackground" -> editor.putBoolean(
                    LOCK_IN_BACKGROUND,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "biometricsprotection" -> editor.putBoolean(
                    BIOMETRICS_PROTECTION,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "exportdecimalseparator" -> editor.putString(
                    EXPORT_DECIMAL_SEPARATOR,
                    value
                )

                APPLICATION_PREFIX + "exportgroupseparator" -> editor.putString(
                    EXPORT_GROUP_SEPARATOR,
                    value
                )

                APPLICATION_PREFIX + "exportdateformat" -> editor.putString(
                    EXPORT_DATE_FORMAT,
                    value
                )

                APPLICATION_PREFIX + "fieldsorder" -> editor.putString(EXPORT_FIELDS_ORDER, value)
                PREFS_VERSION -> editor.putInt(PREFS_VERSION, value!!.toInt())
                APPLICATION_PREFIX + "autogeneratetransactionnumber" -> editor.putBoolean(
                    AUTO_GENERATE_TRANSACTION_NUMBER,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "autorundatabasecheck" -> editor.putBoolean(
                    AUTORUN_DATABASE_CHECK,
                    java.lang.Boolean.parseBoolean(value)
                )

                APPLICATION_PREFIX + "yearlyvaluesondashboard" -> editor.putBoolean(
                    SHOW_YEARLY_VALUES_ON_DASHBOARD,
                    java.lang.Boolean.parseBoolean(value)
                )
            }
        }
        //Removing review data
        resetDashboard(editor)
        editor.apply()
    }

    fun resetDashboard(fragment: Fragment) {
        fragment.context?.let {
            resetDashboard(it)
        }
    }

    fun resetDashboard(context: Context) {
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        val editor = preferences.edit()
        resetDashboard(editor)
        editor.apply()
    }

    private fun resetDashboard(editor: SharedPreferences.Editor) {
        editor
            .remove("review_day_income")
            .remove("review_day_expense")
            .remove("review_week_income")
            .remove("review_week_expense")
            .remove("review_month_income")
            .remove("review_month_expense")
            .remove("review_year_income")
            .remove("review_year_expense")
            .remove("review_total_balance")
            .remove("review_last_update_date")
    }

    fun proVersionStatus(context: Context): PurchaseStatus {
        if (BuildConfig.DEBUG) return PurchaseStatus.Purchased

        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.add(Calendar.DATE, -7)
        val weekAgo = calendar.time.time

        //No check timestamp or last time checked is more than a week ago
        if (!sharedPreferences.contains(PRO_VERSION_AVAILABILITY) ||
            !sharedPreferences.contains(PRO_VERSION_LAST_CHECK) || ((sharedPreferences.getLong(
                PRO_VERSION_LAST_CHECK,
                0
            ) - weekAgo) < 0)
        ) return PurchaseStatus.Unknown

        return if (sharedPreferences.getBoolean(
                PRO_VERSION_AVAILABILITY,
                false
            )
        ) PurchaseStatus.Purchased else PurchaseStatus.NotPurchased
    }

    fun isProVersion(context: Context): Boolean {
        return proVersionStatus(context) == PurchaseStatus.Purchased
    }

    fun fulfillProVersion(context: Context, fulfilled: Boolean) {
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
        sharedPreferences.edit {
            putBoolean(PRO_VERSION_AVAILABILITY, fulfilled)
            if (fulfilled)
                putLong(PRO_VERSION_LAST_CHECK, Date().time)
            else
                remove(PRO_VERSION_LAST_CHECK)
        }
    }

    private fun restoreCustomReports(
        activity: Activity,
        xmlString: String,
        options: List<Option>,
        database: SupportSQLiteDatabase
    ) {
        val factory = DocumentBuilderFactory.newInstance()
        val configs = HashMap<String, String?>()
        try {
            val builder = factory.newDocumentBuilder()
            val dom = builder.parse(InputSource(StringReader(xmlString)))
            val root = dom.documentElement
            val parentNodes = root.childNodes
            val prefs =
                activity.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE)
            val prefsEditor = prefs.edit()
            prefsEditor.clear()
            var index = 0
            for (i in 0 until parentNodes.length) {
                val parentNode = parentNodes.item(i)
                val reportInfoNodes = parentNode.childNodes
                var configName = ""
                var name: String? = ""
                var description: String? = ""
                var className: String? = ""
                for (j in 0 until reportInfoNodes.length) {
                    val childNode = reportInfoNodes.item(j)
                    val value = childNode.textContent
                    when (childNode.nodeName) {
                        "ConfigName" -> configName = value
                        "Description" -> description = value
                        "Name" -> name = value
                        "ReportType" -> className = getReportClassName(value)
                    }
                }
                if (!name.isNullOrBlank() && configName.isNotBlank()
                    && !className.isNullOrBlank()
                ) {
                    prefsEditor.putString("ConfigName$index", configName)
                    if (!description.isNullOrBlank()) {
                        prefsEditor.putString("Description$index", description)
                    }
                    prefsEditor.putString("Name$index", name)
                    prefsEditor.putString("Class$index", className)
                    configs[configName] = className
                    ++index
                }
            }
            if (index > 0) {
                prefsEditor.putInt("Count", index)
            }
            prefsEditor.apply()
        } catch (e: Exception) {
            val properties = hashMapOf(
                "Source" to "PreferencesHelper.restoreCustomReports",
                "xmlString" to xmlString
            )
            CrashesHelper.logError(e, properties)
        }
        if (configs.isNotEmpty()) {
            for (config in configs.keys) {
                for ((_, name, value) in options) {
                    if (name.startsWith("container_report_") && name.endsWith(config)) {
                        val className = configs[config]
                        val prefs = activity.getSharedPreferences(
                            String.format(
                                "Report_%s_%s",
                                className,
                                config
                            ),
                            Context.MODE_PRIVATE
                        )
                        processReportConfiguration(prefs, value!!, database)
                        break
                    }
                }
            }
        }
    }

    private fun processReportConfiguration(
        preferences: SharedPreferences,
        preferencesXmlString: String,
        database: SupportSQLiteDatabase
    ) {
        var xmlString = preferencesXmlString
        // Checking wherever need to update report
        val startIndex = preferencesXmlString.indexOf("<Name>CurrencyID</Name>")
        if (startIndex > 0) {
            val endIndex = preferencesXmlString.indexOf("</ContainerValue>", startIndex)
            val guidIndex = preferencesXmlString.indexOf(
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;&lt;guid&gt;",
                startIndex
            )
            if (guidIndex < 0 || guidIndex > endIndex) {
                // No guid definitions for CurrencyID - updating report
                xmlString = PreferenceMigration9.patchReportXmlList(
                    database,
                    xmlString,
                    "Accounts",
                    "Account"
                )
                xmlString = PreferenceMigration9.patchReportXmlList(
                    database,
                    xmlString,
                    "Categories",
                    "Category"
                )
                xmlString = PreferenceMigration9.patchReportXmlList(
                    database,
                    xmlString,
                    "Projects",
                    "Project"
                )
                xmlString = PreferenceMigration9.patchReportXmlList(
                    database,
                    xmlString,
                    "Receivers",
                    "Receiver"
                )
                xmlString = PreferenceMigration9.patchReportXmlId(
                    database,
                    xmlString,
                    "CurrencyID",
                    "Currency"
                )
                xmlString = PreferenceMigration9.patchReportXmlId(
                    database,
                    xmlString,
                    "AccountID",
                    "Account"
                )
            }
        }
        val editor = preferences.edit()
        editor.clear()
        val factory = DocumentBuilderFactory.newInstance()
        try {
            val builder = factory.newDocumentBuilder()
            val dom = builder.parse(InputSource(StringReader(xmlString)))
            val root = dom.documentElement
            val parentNodes = root.childNodes
            for (i in 0 until parentNodes.length) {
                val containerNode = parentNodes.item(i)
                var name: String? = null
                var value: String? = null
                val containerItems = containerNode.childNodes
                for (j in 0 until containerItems.length) {
                    val node = containerItems.item(j)
                    if (node.nodeName == "Name") {
                        name = node.textContent
                    } else if (node.nodeName == "Value") {
                        value = node.textContent
                    }
                }
                if (!name.isNullOrBlank() && !value.isNullOrBlank()) {
                    val valueDom = builder.parse(InputSource(StringReader(value)))
                    val valueRoot = valueDom.documentElement
                    when (name) {
                        ReportConfiguration.DateRangeName -> editor.putInt(
                            name,
                            ReportDateRange.valueOf(valueRoot.textContent).ordinal
                        )

                        ReportConfiguration.DateRangeStartName, ReportConfiguration.DateRangeEndName -> editor.putString(
                            name,
                            valueRoot.textContent.replace("Z$".toRegex(), "+0000")
                        )

                        ReportConfiguration.AccountsName, ReportConfiguration.CategoriesName, ReportConfiguration.ProjectsName, ReportConfiguration.ReceiversName, ReportConfiguration.TagsName -> {
                            val set = ArrayList<String>()
                            val nodeList = valueRoot.childNodes
                            var k = 0
                            while (k < nodeList.length) {
                                val content = nodeList.item(k).textContent
                                try {
                                    UUID.fromString(content)
                                    set.add(content)
                                } catch (ignored: IllegalArgumentException) {
                                }
                                ++k
                            }
                            editor.putString(name, set.joinToString(","))
                        }

                        ReportConfiguration.CurrencyIdName, ReportConfiguration.AccountIdName -> {
                            val v = when (valueRoot.textContent) {
                                null, "null" -> emptyGuid()
                                else -> valueRoot.textContent.toUUID()
                            }
                            if (v.isEmpty())
                                editor.remove(name)
                            else
                                editor.putUUID(name, v)
                        }

                        ReportConfiguration.ReportFrequencyName -> editor.putInt(
                            name,
                            ReportFrequency.valueOf(valueRoot.textContent).ordinal
                        )

                        ReportConfiguration.YearStartMonthName -> editor.putInt(
                            name,
                            Integer.parseInt(valueRoot.textContent)
                        )

                        ReportConfiguration.IncludeSubcategoriesName, ReportConfiguration.SplitCategoriesName, ReportConfiguration.SplitProjectsName, ReportConfiguration.IncludeEmptyReceiverName, ReportConfiguration.IncludeEmptyCategoryName, ReportConfiguration.IncludeEmptyProjectName, ReportConfiguration.WithoutTagsName -> editor.putBoolean(
                            name,
                            java.lang.Boolean.parseBoolean(valueRoot.textContent)
                        )

                        ReportConfiguration.ConfirmStatusName -> editor.putInt(
                            name,
                            ConfirmStatus.valueOf(valueRoot.textContent).ordinal
                        )
                    }
                }
            }
        } catch (e: Exception) {
            val properties = hashMapOf(
                "Source" to "PreferencesHelper.processReportConfiguration",
                "preferencesXmlString" to preferencesXmlString
            )
            CrashesHelper.logError(e, properties)
        }
        editor.apply()
    }

    private fun restoreTransactionFieldsOrder(activity: Activity, xmlString: String) {
        val factory = DocumentBuilderFactory.newInstance()
        try {
            val builder = factory.newDocumentBuilder()
            val dom = builder.parse(InputSource(StringReader(xmlString)))
            val root = dom.documentElement
            val valueNodes = root.getElementsByTagName("ContainerValue")
            val prefs = activity.getSharedPreferences(
                TRANSACTION_FIELDS_ORDER_CONTAINER,
                Context.MODE_PRIVATE
            )
            val prefsEditor = prefs.edit()
            prefsEditor.clear()
            for (i in 0 until valueNodes.length) {
                val valueNode = valueNodes.item(i)
                val subNodes = valueNode.childNodes
                var fieldName: String? = ""
                var fieldPosition = -1
                for (j in 0 until subNodes.length) {
                    val childNode = subNodes.item(j)
                    val value = childNode.textContent
                    when (childNode.nodeName) {
                        "Name" -> fieldName = value
                        "Value" -> fieldPosition = extractIntFromXml(value)
                    }
                }
                if (!fieldName.isNullOrBlank() && fieldPosition >= 0) {
                    prefsEditor.putInt(fieldName, fieldPosition)
                }
            }
            prefsEditor.apply()
        } catch (e: Exception) {
            val properties = hashMapOf(
                "Source" to "PreferencesHelper.restoreTransactionFieldsOrder",
                "xmlString" to xmlString
            )
            CrashesHelper.logError(e, properties, null)
        }
    }

    private fun extractIntFromXml(xmlString: String): Int {
        val factory = DocumentBuilderFactory.newInstance()
        return try {
            val builder = factory.newDocumentBuilder()
            val dom = builder.parse(InputSource(StringReader(xmlString)))
            val root = dom.documentElement
            root.textContent.toInt()
        } catch (e: Exception) {
            val properties = hashMapOf(
                "Source" to "PreferencesHelper.extractIntFromXml",
                "xmlString" to xmlString
            )
            CrashesHelper.logError(e, properties, null)
            -1
        }
    }

    private fun restoreDefaultReports(
        activity: Activity,
        containers: String?,
        options: List<Option>,
        database: SupportSQLiteDatabase
    ) {
        for (containerName in containers!!.split(",".toRegex()).toTypedArray()) {
            if (containerName.startsWith("Report_") && containerName.endsWith("_Default")) {
                for ((_, name, value) in options) {
                    if (name.startsWith("container_" + containerName.lowercase(Locale.getDefault()))) {
                        val className = getReportClassName(
                            containerName.replace("Report_", "").replace("_Default", "")
                        )
                        if (!className.isNullOrBlank()) {
                            val prefs = activity.getSharedPreferences(
                                String.format(
                                    "Report_%s_%s",
                                    className,
                                    "Default"
                                ),
                                Context.MODE_PRIVATE
                            )
                            processReportConfiguration(prefs, value!!, database)
                        }
                        break
                    }
                }
            }
        }
    }

    private fun getReportClassName(className: String): String? {
        when (className) {
            "MoneyWallet.Reports.ViewModel.AccountBalanceViewModel" -> return AccountBalanceReportViewModel::class.java.name
            "MoneyWallet.Reports.ViewModel.DailyExpensesViewModel" -> return DailyExpensesReportViewModel::class.java.name
            "MoneyWallet.Reports.ViewModel.DynamicsInCategoriesViewModel" -> return DynamicsInCategoriesReportViewModel::class.java.name
            "MoneyWallet.Reports.ViewModel.ExpenseCategoriesViewModel" -> return ExpenseCategoriesReportViewModel::class.java.name
            "MoneyWallet.Reports.ViewModel.IncomeCategoriesViewModel" -> return IncomeCategoriesReportViewModel::class.java.name
            "MoneyWallet.Reports.ViewModel.NetWorthViewModel" -> return NetWorthReportViewModel::class.java.name
            "MoneyWallet.Reports.ViewModel.ProfitAndLossViewModel" -> return ProfitAndLossReportViewModel::class.java.name
            "MoneyWallet.Reports.ViewModel.ProjectsReportViewModel" -> return ProjectsReportViewModel::class.java.name
            "MoneyWallet.Reports.ViewModel.ReceiversViewModel" -> return ReceiversReportViewModel::class.java.name
            "MoneyWallet.Reports.ViewModel.TagsViewModel" -> return TagsReportViewModel::class.java.name
        }
        return null
    }

    private fun getReportExternalClassName(reportType: String?): String? {
        return when (reportType) {
            AccountBalanceReportViewModel::class.java.name -> {
                "MoneyWallet.Reports.ViewModel.AccountBalanceViewModel"
            }

            DailyExpensesReportViewModel::class.java.name -> {
                "MoneyWallet.Reports.ViewModel.DailyExpensesViewModel"
            }

            DynamicsInCategoriesReportViewModel::class.java.name -> {
                "MoneyWallet.Reports.ViewModel.DynamicsInCategoriesViewModel"
            }

            ExpenseCategoriesReportViewModel::class.java.name -> {
                "MoneyWallet.Reports.ViewModel.ExpenseCategoriesViewModel"
            }

            IncomeCategoriesReportViewModel::class.java.name -> {
                "MoneyWallet.Reports.ViewModel.IncomeCategoriesViewModel"
            }

            NetWorthReportViewModel::class.java.name -> {
                "MoneyWallet.Reports.ViewModel.NetWorthViewModel"
            }

            ProfitAndLossReportViewModel::class.java.name -> {
                "MoneyWallet.Reports.ViewModel.ProfitAndLossViewModel"
            }

            ProjectsReportViewModel::class.java.name -> {
                "MoneyWallet.Reports.ViewModel.ProjectsReportViewModel"
            }

            ReceiversReportViewModel::class.java.name -> {
                "MoneyWallet.Reports.ViewModel.ReceiversViewModel"
            }

            TagsReportViewModel::class.java.name -> {
                "MoneyWallet.Reports.ViewModel.TagsViewModel"
            }

            else -> {
                null
            }
        }
    }

    fun getAppExitConfirmation(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context)
            .getBoolean(APP_EXIT_CONFIRMATION, true)

    fun getPreserveDecimals(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PRESERVE_DECIMALS, false)

    fun getLastUsedAccountId(preferences: SharedPreferences, db: MoneyWalletDatabase): UUID {
        var accountId = preferences.getUUID(LAST_USED_ACCOUNT_ID)
        if (accountId.isNotEmpty() && db.accountDao[accountId] == null) {
            accountId = emptyGuid()
            preferences.edit { remove(LAST_USED_ACCOUNT_ID) }
        }
        return accountId
    }

    fun getTransactionDateFormat(preferences: SharedPreferences): String {
        return preferences.getString(TRANSACTION_DATE_FORMAT, "dd/MM")!!.replace("/", ".")
    }

    fun getTransactionDateFormat(context: Context): String =
        getTransactionDateFormat(PreferenceManager.getDefaultSharedPreferences(context))

    fun getExportDateFormat(context: Context): String {
        return PreferenceManager.getDefaultSharedPreferences(context)
            .getString(EXPORT_DATE_FORMAT, SimpleDateFormat.getDateInstance().toString())!!
    }

    fun setExportDateFormat(context: Context, value: String?) {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit { putString(EXPORT_DATE_FORMAT, value) }
    }

    fun getExportDecimalSeparator(context: Context): String {
        return PreferenceManager.getDefaultSharedPreferences(context)
            .getString(
                EXPORT_DECIMAL_SEPARATOR,
                DecimalFormatSymbols.getInstance().decimalSeparator.toString()
            )!!
    }

    fun setExportDecimalSeparator(context: Context, value: String?) {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit { putString(EXPORT_DECIMAL_SEPARATOR, value) }
    }

    fun getExportGroupSeparator(context: Context): String {
        return PreferenceManager.getDefaultSharedPreferences(context)
            .getString(
                EXPORT_GROUP_SEPARATOR,
                DecimalFormatSymbols.getInstance().groupingSeparator.toString()
            )!!
    }

    fun setExportGroupSeparator(context: Context, value: String?) {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit { putString(EXPORT_GROUP_SEPARATOR, value) }
    }

    fun isFnsEnabled(context: Context): Boolean {
        return (PreferenceManager.getDefaultSharedPreferences(context)
            .getBoolean(FILL_SPLIT_FROM_RECEIPT, false)
                && getFnsLogin(context).isNotBlank()
                && getFnsPassword(context).isNotBlank())
    }

    fun setFnsLogin(context: Context, value: String?) {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit { putString(FNS_LK_LOGIN, encrypt(value!!)) }
    }

    fun getFnsLogin(context: Context): String {
        val value = PreferenceManager.getDefaultSharedPreferences(context)
            .getString(FNS_LK_LOGIN, "")
        return if (!value.isNullOrBlank()) decrypt(value) else value!!
    }

    fun setFnsPassword(context: Context, value: String?) {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit { putString(FNS_LK_PASSWORD, encrypt(value!!)) }
    }

    fun getFnsPassword(context: Context): String {
        val value = PreferenceManager.getDefaultSharedPreferences(context)
            .getString(FNS_LK_PASSWORD, "")
        return if (!value.isNullOrBlank()) decrypt(value) else value!!
    }

    fun getSharedDataEnabled(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context)
            .getBoolean(SHARED_DATA_ENABLED, false)

    fun setSharedDataEnabled(context: Context, value: Boolean) =
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit {
                putBoolean(SHARED_DATA_ENABLED, value)
            }

    fun getSyncEnabled(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context).getBoolean(SYNC_ENABLED, false)

    fun setSyncEnabled(context: Context, value: Boolean) =
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit { putBoolean(SYNC_ENABLED, value) }

    fun getAutoSyncEnabled(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context).getBoolean(AUTO_SYNC, false)

    fun setAutoSyncEnabled(context: Context, value: Boolean) =
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit { putBoolean(AUTO_SYNC, value) }

    fun getAutoSyncWifiOnly(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context)
            .getBoolean(AUTO_SYNC_WIFI_ONLY, false)

    fun getSyncShowResults(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context).getBoolean(SYNC_SHOW_RESULTS, true)

    fun getSyncShowWithResultsOnly(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context)
            .getBoolean(SYNC_SHOW_WITH_RESULTS_ONLY, false)

    fun getAutogenerateTransactionNumber(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context)
            .getBoolean(AUTO_GENERATE_TRANSACTION_NUMBER, false)

    fun isQrCodeScanVisible(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context)
            .getBoolean(QRCODE_SCAN_ICON_VISIBLE, true)

    fun getAutorunDatabaseCheck(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context)
            .getBoolean(AUTORUN_DATABASE_CHECK, true)

    fun getShowHiddenAccounts(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(SHOW_CLOSED_ACCOUNTS, true)

    fun getShowHiddenAccounts(context: Context): Boolean =
        getShowHiddenAccounts(PreferenceManager.getDefaultSharedPreferences(context))

    fun setShowHiddenAccounts(context: Context, value: Boolean) =
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit { putBoolean(SHOW_CLOSED_ACCOUNTS, value) }

    fun getAccountsOrder(prefs: SharedPreferences): String =
        prefs.getString(ACCOUNTS_ORDER, "") ?: ""

    fun getAccountsOrder(context: Context): String =
        getAccountsOrder(PreferenceManager.getDefaultSharedPreferences(context))

    fun getShowGroupOfAccounts(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(VIEW_GROUPS_OF_ACCOUNTS, false)

    fun getShowGroupOfAccounts(context: Context): Boolean =
        getShowGroupOfAccounts(PreferenceManager.getDefaultSharedPreferences(context))

    fun setShowGroupOfAccounts(context: Context, value: Boolean) =
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit { putBoolean(VIEW_GROUPS_OF_ACCOUNTS, value) }

    fun isShowYearlyValuesOnDashboard(context: Context): Boolean =
        PreferenceManager.getDefaultSharedPreferences(context)
            .getBoolean(SHOW_YEARLY_VALUES_ON_DASHBOARD, false)

    private fun setUUID(preferences: SharedPreferences, option: String, uuid: UUID?) {
        preferences.edit {
            if (uuid == null || uuid.isEmpty())
                remove(option)
            else
                putUUID(option, uuid)
        }
    }

    fun check(context: Context, database: MoneyWalletDatabase) {
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        if (preferences.contains(LAST_USED_ACCOUNT_ID) && preferences.all[LAST_USED_ACCOUNT_ID] !is String) {
            val uuid =
                database.idReferenceDao.get("Account", preferences.getInt(LAST_USED_ACCOUNT_ID, -1))
            setUUID(preferences, LAST_USED_ACCOUNT_ID, uuid)
        }
        if (preferences.contains("last_used_category_id") && preferences.all["last_used_category_id"] !is String) {
            val uuid = database.idReferenceDao.get(
                "Category",
                preferences.getInt("last_used_category_id", -1)
            )
            setUUID(preferences, "last_used_category_id", uuid)
        }
        if (preferences.contains("last_used_transfer_account_id") && preferences.all["last_used_transfer_account_id"] !is String) {
            val uuid = database.idReferenceDao.get(
                "Account",
                preferences.getInt("last_used_transfer_account_id", -1)
            )
            setUUID(preferences, "last_used_transfer_account_id", uuid)
        }
        if (preferences.contains("last_used_project_id") && preferences.all["last_used_project_id"] !is String) {
            val uuid = database.idReferenceDao.get(
                "Project",
                preferences.getInt("last_used_project_id", -1)
            )
            setUUID(preferences, "last_used_project_id", uuid)
        }
    }

    fun backupValues(context: Context, dao: OptionDao) {
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        updateOrRemoveOptionsValue(PREFS_VERSION, PREFS_VERSION, 0, preferences, dao)
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "viewgroupsofaccounts",
            VIEW_GROUPS_OF_ACCOUNTS,
            false,
            preferences,
            dao
        )
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "theme",
            APP_THEME,
            "System",
            preferences,
            dao
        )
        updateOptionsValue(
            APPLICATION_PREFIX + "transactionautofill",
            preferences.getBoolean(TRANSACTION_AUTO_FILL, true),
            dao
        )
        updateOptionsValue(
            APPLICATION_PREFIX + "autocorrectamount",
            preferences.getBoolean(TRANSACTION_AUTO_CORRECT_AMOUNT, true),
            dao
        )
        updateOptionsValue(
            APPLICATION_PREFIX + "preservedecimals",
            preferences.getBoolean(PRESERVE_DECIMALS, false),
            dao
        )
        updateOptionsValue(
            APPLICATION_PREFIX + "appexitconfirmation",
            preferences.getBoolean(APP_EXIT_CONFIRMATION, true),
            dao
        )
        updateOptionsValue(
            APPLICATION_PREFIX + "scheduleexecuteconfirmation",
            preferences.getBoolean(SCHEDULE_EXECUTION_CONFIRMATION, true),
            dao
        )
        updateOptionsValue(
            APPLICATION_PREFIX + "transactionchangescancellationconfirmation",
            preferences.getBoolean(TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION, true),
            dao
        )
        updateOptionsValue(
            APPLICATION_PREFIX + "transactiondateformat",
            getTransactionDateFormat(preferences),
            dao
        )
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
        updateOptionsValue(
            APPLICATION_PREFIX + "passwordprotection",
            preferences.getBoolean(PASSWORD_PROTECTION, false),
            dao
        )
        updateOptionsValue(
            APPLICATION_PREFIX + "biometricsprotection",
            preferences.getBoolean(BIOMETRICS_PROTECTION, false),
            dao
        )
        updateOptionsValue(
            APPLICATION_PREFIX + "protectquickinput",
            preferences.getBoolean(PROTECT_QUICK_INPUT, true),
            dao
        )
        updateOptionsValue(
            APPLICATION_PREFIX + "lockinbackground",
            preferences.getBoolean(LOCK_IN_BACKGROUND, true),
            dao
        )
        updateOptionsValue(
            APPLICATION_PREFIX + "viewclosedaccount",
            preferences.getBoolean(SHOW_CLOSED_ACCOUNTS, false),
            dao
        )
        updateOptionsValue(
            APPLICATION_PREFIX + "activatereceiversearch",
            preferences.getBoolean(ACTIVATE_RECEIVER_SEARCH, true),
            dao
        )
        updateOptionsValue(
            APPLICATION_PREFIX + "activatecategorysearch",
            preferences.getBoolean(ACTIVATE_CATEGORY_SEARCH, true),
            dao
        )
        updateOptionsValue(
            APPLICATION_PREFIX + "activateprojectsearch",
            preferences.getBoolean(ACTIVATE_PROJECT_SEARCH, true),
            dao
        )
        updateOptionsValue(
            APPLICATION_PREFIX + "usecontacts",
            preferences.getBoolean(USE_CONTACTS, true),
            dao
        )
        updateOptionsValue(
            APPLICATION_PREFIX + "qrcodescanvisible",
            preferences.getBoolean(QRCODE_SCAN_ICON_VISIBLE, true),
            dao
        )
        updateOrRemoveUUIDOptionsValue(
            APPLICATION_PREFIX + "lastusedaccountid",
            LAST_USED_ACCOUNT_ID,
            preferences,
            dao
        )
        updateOrRemoveUUIDOptionsValue(
            APPLICATION_PREFIX + "lastusedcategoryid",
            "last_used_category_id",
            preferences,
            dao
        )
        updateOrRemoveUUIDOptionsValue(
            APPLICATION_PREFIX + "lastusedtransferaccountid",
            "last_used_transfer_account_id",
            preferences,
            dao
        )
        updateOrRemoveUUIDOptionsValue(
            APPLICATION_PREFIX + "lastusedprojectid",
            "last_used_project_id",
            preferences,
            dao
        )

        //Export options
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "exportdecimalseparator",
            EXPORT_DECIMAL_SEPARATOR,
            null,
            preferences,
            dao
        )
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "exportgroupseparator",
            EXPORT_GROUP_SEPARATOR,
            null,
            preferences,
            dao
        )
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "exportdateformat",
            EXPORT_DATE_FORMAT,
            null,
            preferences,
            dao
        )
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "fieldsorder",
            EXPORT_FIELDS_ORDER,
            null,
            preferences,
            dao
        )

        //AppCenter
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "crashesenabled",
            CRASH_REPORTS_ENABLED,
            true,
            preferences,
            dao
        )
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "crashesautosend",
            CRASH_REPORTS_AUTO_SEND,
            false,
            preferences,
            dao
        )
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "analyticsenabled",
            ANALYTICS_ENABLED,
            true,
            preferences,
            dao
        )
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "fillsplitfromreceipt",
            FILL_SPLIT_FROM_RECEIPT,
            false,
            preferences,
            dao
        )
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "fnslklogin",
            FNS_LK_LOGIN,
            "",
            preferences,
            dao
        )
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "fnslkpassword",
            FNS_LK_PASSWORD,
            "",
            preferences,
            dao
        )
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "showtransactiontime",
            SHOW_TRANSACTION_TIME,
            false,
            preferences,
            dao
        )
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "resetdatabasesettings",
            RESET_DATABASE_SETTINGS,
            "",
            preferences,
            dao
        )
        if (preferences.contains(AUTO_FILLING_FIELDS)) {
            updateOptionsValue(
                APPLICATION_PREFIX + "autofillingfields",
                preferences.getString(AUTO_FILLING_FIELDS, "")!!.split(",".toRegex())
                    .joinToString("&") { "$it=True" },
                dao
            )
        } else
            removeOptionsValue(APPLICATION_PREFIX + "autofillingfields", dao)
        val language = preferences.getString(APP_LANGUAGE, null)
        if (!language.isNullOrBlank() && language != "System") {
            updateOptionsValue(APPLICATION_PREFIX + "currentlanguage", language, dao)
        } else {
            removeOptionsValue(APPLICATION_PREFIX + "currentlanguage", dao)
        }
        //Accounts order
        val order = preferences.getString(ACCOUNTS_ORDER, "")
        if (!order.isNullOrBlank()) {
            updateOptionsValue(APPLICATION_PREFIX + "accountsorder", order, dao)
        } else {
            removeOptionsValue(APPLICATION_PREFIX + "accountsorder", dao)
        }
        //Budgets order
        val budgetsOrder = preferences.getString(BUDGETS_ORDER, "")
        if (!budgetsOrder.isNullOrBlank()) {
            updateOptionsValue(APPLICATION_PREFIX + "budgetsorder", budgetsOrder, dao)
        } else {
            removeOptionsValue(APPLICATION_PREFIX + "budgetsorder", dao)
        }
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "autogeneratetransactionnumber",
            AUTO_GENERATE_TRANSACTION_NUMBER,
            false,
            preferences,
            dao
        )
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "autorundatabasecheck",
            AUTORUN_DATABASE_CHECK,
            true,
            preferences,
            dao
        )
        updateOrRemoveOptionsValue(
            APPLICATION_PREFIX + "yearlyvaluesondashboard",
            SHOW_YEARLY_VALUES_ON_DASHBOARD,
            true,
            preferences,
            dao
        )
        //Reports
        backupStandardReportSettings(context, dao)
        backupCustomReportSettings(context, dao)
        //Transaction fields order
        backupTransactionFieldsOrder(context, dao)
        //Containers
        backupContainers(context, dao)
    }

    private fun updateOrRemoveOptionsValue(
        externalName: String,
        internalName: String,
        defaultValue: String?,
        preferences: SharedPreferences,
        dao: OptionDao
    ) {
        if (preferences.contains(internalName)) {
            updateOptionsValue(externalName, preferences.getString(internalName, defaultValue), dao)
        } else {
            removeOptionsValue(externalName, dao)
        }
    }

    private fun updateOrRemoveUUIDOptionsValue(
        externalName: String,
        internalName: String,
        preferences: SharedPreferences,
        dao: OptionDao
    ) {
        if (preferences.contains(internalName)) {
            updateOptionsValue(
                externalName,
                preferences.getUUID(internalName).asString(),
                dao
            )
        } else {
            removeOptionsValue(externalName, dao)
        }
    }

    private fun updateOrRemoveOptionsValue(
        externalName: String,
        internalName: String,
        defaultValue: Int,
        preferences: SharedPreferences,
        dao: OptionDao
    ) {
        if (preferences.contains(internalName)) {
            updateOptionsValue(
                externalName,
                preferences.getInt(internalName, defaultValue).toString(),
                dao
            )
        } else {
            removeOptionsValue(externalName, dao)
        }
    }

    private fun updateOrRemoveOptionsValue(
        externalName: String,
        internalName: String,
        defaultValue: Boolean,
        preferences: SharedPreferences,
        dao: OptionDao
    ) {
        if (preferences.contains(internalName)) {
            updateOptionsValue(
                externalName,
                java.lang.Boolean.toString(preferences.getBoolean(internalName, defaultValue)),
                dao
            )
        } else {
            removeOptionsValue(externalName, dao)
        }
    }

    private fun updateOptionsValue(name: String, value: Boolean, dao: OptionDao) {
        updateOptionsValue(name, java.lang.Boolean.toString(value), dao)
    }

    private fun updateOptionsValue(name: String, value: String?, dao: OptionDao) {
        var option = dao.find(name)
        if (option == null) {
            option = Option(name, value)
            dao.add(option)
        } else {
            option.value = value
            dao.update(option)
        }
    }

    private fun removeOptionsValue(name: String, dao: OptionDao) {
        val entity = dao.find(name)
        if (entity != null) {
            dao.remove(entity)
        }
    }

    fun reorderAccountList(
        list: MutableList<AccountWithCurrency>,
        context: Context,
        filterHidden: Boolean = true
    ) {
        if (list.isEmpty())
            return
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
        val orderValue = sharedPreferences.getString(ACCOUNTS_ORDER, "") ?: ""
        if (orderValue.isNotBlank()) {
            val itemsList = ArrayList(listOf(*orderValue.split(",".toRegex()).toTypedArray()))
            if (itemsList.isNotEmpty()) {
                var i = 0
                var changed = false
                while (i < itemsList.size) {
                    val account = list.firstOrNull { it.account.id.asString() == itemsList[i] }
                    if (account != null) {
                        list.remove(account)
                        list.add(i, account)
                        ++i
                    } else {
                        itemsList.removeAt(i)
                        changed = true
                    }
                }
                if (changed) {
                    sharedPreferences.edit {
                        putString(
                            ACCOUNTS_ORDER,
                            itemsList.joinToString(",")
                        )
                    }
                }
            }
        }
        //Removing hidden accounts
        if (filterHidden) {
            val showClosedAccounts = sharedPreferences.getBoolean(SHOW_CLOSED_ACCOUNTS, true)
            if (!showClosedAccounts) {
                var i = 0
                while (i < list.size) {
                    if (!list[i].account.isOpen) {
                        list.removeAt(i)
                    } else {
                        ++i
                    }
                }
            }
        }
    }

    @SuppressLint("VisibleForTests")
    fun configureAnalytics(context: Context) {
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        val analyticsEnabled = preferences.getBoolean(ANALYTICS_ENABLED, true)
        val crashReportsEnabled = preferences.getBoolean(CRASH_REPORTS_ENABLED, true)
        val autoSend = preferences.getBoolean(CRASH_REPORTS_AUTO_SEND, false)
        // AppCenter
        Analytics.setEnabled(analyticsEnabled)
        Crashes.setEnabled(crashReportsEnabled)
        if (autoSend) {
            Crashes.notifyUserConfirmation(Crashes.ALWAYS_SEND)
        } else {
            context.getSharedPreferences("AppCenter", Context.MODE_PRIVATE).edit {
                remove(Crashes.PREF_KEY_ALWAYS_SEND)
            }
        }

        AnalyticsHelper.configureAnalytics(context, analyticsEnabled, crashReportsEnabled)
    }

    private fun backupStandardReportSettings(context: Context, dao: OptionDao) {
        val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
        if (prefsDir.exists() && prefsDir.isDirectory) {
            val list = prefsDir.list() ?: return
            for (prefsFileName in list) {
                val prefsFileName1 =
                    prefsFileName.substring(0, prefsFileName.lastIndexOf(".xml") - 1)
                if (prefsFileName1.startsWith("Report_") && prefsFileName1.endsWith("_Default")) {
                    val customReportPrefs =
                        context.getSharedPreferences(prefsFileName1, Context.MODE_PRIVATE)
                    if (customReportPrefs.all.isEmpty()) continue
                    val configBuilder = StringBuilder(
                        """<?xml version="1.0" encoding="utf-16"?>
<ArrayOfContainerValue xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xmlns:xsd="http://www.w3.org/2001/XMLSchema">"""
                    )
                    backupCustomReportPreferences(customReportPrefs, configBuilder)
                    configBuilder.append("</ArrayOfContainerValue>")
                    //Сохраняем параметры конректного отчета
                    val containerName = "container_" + prefsFileName1.lowercase(Locale.getDefault())
                    var reportOptions = dao.find(containerName)
                    if (reportOptions == null) {
                        reportOptions = Option()
                        reportOptions.name = containerName
                    }
                    reportOptions.value = configBuilder.toString()
                    if (reportOptions.id.isEmpty()) {
                        dao.add(reportOptions)
                    } else {
                        dao.update(reportOptions)
                    }
                }
            }
        }
    }

    private fun backupCustomReportSettings(context: Context, dao: OptionDao) {
        val preferences =
            context.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE)
        var reports = dao.find("customreports")
        if (preferences.all.isNotEmpty()) {
            if (reports == null) {
                reports = Option()
                reports.name = "customreports"
            }
            //
            val count = preferences.getInt("Count", 0)
            val builder = StringBuilder(
                "<?xml version=\"1.0\" encoding=\"utf-16\"?>" +
                        "<ArrayOfReportInfo xmlns:i=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns=\"http://schemas.datacontract.org/2004/07/MoneyWallet.Reports.Model\">"
            )
            for (i in 0 until count) {
                var reportType = preferences.getString("Class$i", "")
                if (reportType.isNullOrBlank()) continue
                reportType = getReportExternalClassName(reportType)
                if (reportType.isNullOrBlank()) continue
                val configName = preferences.getString("ConfigName$i", "")
                val description = preferences.getString("Description$i", "")
                val reportName = preferences.getString("Name$i", "")
                builder
                    .append("<ReportInfo>")
                    .append("<ConfigName>")
                    .append(configName)
                    .append("</ConfigName>")
                if (!description.isNullOrBlank()) {
                    builder
                        .append("<Description>")
                        .append(description)
                        .append("</Description>")
                }
                builder
                    .append("<IsCustomReport>true</IsCustomReport>")
                    .append("<Name>")
                    .append(reportName)
                    .append("</Name>")
                    .append("<ReportType>")
                    .append(reportType)
                    .append("</ReportType>")
                    .append("</ReportInfo>")
                //Записываем параметры конкретного отчета
                val configBuilder = StringBuilder(
                    """<?xml version="1.0" encoding="utf-16"?>
<ArrayOfContainerValue xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xmlns:xsd="http://www.w3.org/2001/XMLSchema">"""
                )
                val customReportPrefs = context.getSharedPreferences(
                    String.format(
                        "Report_%s_%s",
                        preferences.getString("Class$i", ""),
                        configName
                    ),
                    Context.MODE_PRIVATE
                )
                backupCustomReportPreferences(customReportPrefs, configBuilder)
                configBuilder.append("</ArrayOfContainerValue>")
                //Сохраняем параметры конректного отчета
                if (configName.isNullOrBlank()) continue
                val containerName = String.format(
                    "container_report_%s_%s",
                    reportType.lowercase(Locale.getDefault()),
                    configName.lowercase(Locale.getDefault())
                )
                var reportOptions = dao.find(containerName)
                if (reportOptions == null) {
                    reportOptions = Option()
                    reportOptions.name = containerName
                }
                reportOptions.value = configBuilder.toString()
                if (reportOptions.id.isEmpty()) {
                    dao.add(reportOptions)
                } else {
                    dao.update(reportOptions)
                }
            }
            builder.append("</ArrayOfReportInfo>")
            //
            if (count > 0) {
                reports.value = builder.toString()
                if (reports.id.isEmpty()) {
                    dao.add(reports)
                } else {
                    dao.update(reports)
                }
            } else if (reports.id.isNotEmpty()) {
                dao.remove(reports)
            }
        } else if (reports != null) {
            dao.remove(reports)
        }
    }

    private fun backupCustomReportPreferences(
        preferences: SharedPreferences,
        builder: StringBuilder
    ) {
        val cfg = ReportConfiguration(preferences)
        if (preferences.contains(ReportConfiguration.DateRangeName)) {
            fillContainer(
                builder,
                ReportConfiguration.DateRangeName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;&lt;ReportDateRange&gt;" +
                        cfg.getDateRange(ReportDateRange.Months3).name +
                        "&lt;/ReportDateRange&gt;",
                "MoneyWallet.Reports.ReportDateRange"
            )
        }
        if (preferences.contains(ReportConfiguration.DateRangeStartName)) {
            fillContainer(
                builder,
                ReportConfiguration.DateRangeStartName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;&lt;dateTime&gt;" +
                        preferences.getString(ReportConfiguration.DateRangeStartName, "") +
                        "&lt;/dateTime&gt;",
                "System.DateTime"
            )
        }
        if (preferences.contains(ReportConfiguration.DateRangeEndName)) {
            fillContainer(
                builder,
                ReportConfiguration.DateRangeEndName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;&lt;dateTime&gt;" +
                        preferences.getString(ReportConfiguration.DateRangeEndName, "") +
                        "&lt;/dateTime&gt;",
                "System.DateTime"
            )
        }
        if (preferences.contains(ReportConfiguration.AccountsName)) {
            fillContainer(
                builder,
                ReportConfiguration.AccountsName,
                uuidList(cfg.accounts),
                "System.Guid[]"
            )
        }
        if (preferences.contains(ReportConfiguration.CurrencyIdName)) {
            fillContainer(
                builder,
                ReportConfiguration.CurrencyIdName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;guid&gt;" + cfg.currencyId + "&lt;/guid&gt;",
                "System.Guid"
            )
        }
        if (preferences.contains(ReportConfiguration.ReportFrequencyName)) {
            fillContainer(
                builder,
                ReportConfiguration.ReportFrequencyName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;DatePeriodType&gt;" +
                        cfg.reportFrequency(ReportFrequency.Month).name +
                        "&lt;/DatePeriodType&gt;",
                "MoneyWallet.Reports.DatePeriodType"
            )
        }
        if (preferences.contains(ReportConfiguration.YearStartMonthName)) {
            fillContainer(
                builder,
                ReportConfiguration.YearStartMonthName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;int&gt;" +
                        cfg.yearStartMonth.monthValue +
                        "&lt;/int&gt;",
                "System.Int32"
            )
        }
        if (preferences.contains(ReportConfiguration.CategoriesName)) {
            fillContainer(
                builder,
                ReportConfiguration.CategoriesName,
                uuidList(cfg.categories),
                "System.Guid[]"
            )
        }
        if (preferences.contains(ReportConfiguration.ReceiversName)) {
            fillContainer(
                builder,
                ReportConfiguration.ReceiversName,
                uuidList(cfg.receivers),
                "System.Guid[]"
            )
        }
        if (preferences.contains(ReportConfiguration.ProjectsName)) {
            fillContainer(
                builder,
                ReportConfiguration.ProjectsName,
                uuidList(cfg.projects),
                "System.Guid[]"
            )
        }
        if (preferences.contains(ReportConfiguration.TagsName)) {
            fillContainer(
                builder,
                ReportConfiguration.TagsName,
                uuidList(cfg.tags),
                "System.Guid[]"
            )
        }
        if (preferences.contains(ReportConfiguration.AccountIdName)) {
            fillContainer(
                builder,
                ReportConfiguration.AccountIdName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;guid&gt;" + cfg.accountId.asString() + "&lt;/guid&gt;",
                "System.Guid"
            )
        }
        if (preferences.contains(ReportConfiguration.IncludeEmptyCategoryName)) {
            fillContainer(
                builder,
                ReportConfiguration.IncludeEmptyCategoryName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.considerEmptyCategory()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (preferences.contains(ReportConfiguration.IncludeEmptyProjectName)) {
            fillContainer(
                builder,
                ReportConfiguration.IncludeEmptyProjectName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.considerEmptyProject()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (preferences.contains(ReportConfiguration.WithoutTagsName)) {
            fillContainer(
                builder,
                ReportConfiguration.WithoutTagsName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.considerEmptyProject()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (preferences.contains(ReportConfiguration.IncludeEmptyReceiverName)) {
            fillContainer(
                builder,
                ReportConfiguration.IncludeEmptyReceiverName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.considerEmptyReceiver()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (preferences.contains(ReportConfiguration.ConfirmStatusName)) {
            fillContainer(
                builder,
                ReportConfiguration.ConfirmStatusName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;TransactionConfirmStatus&gt;" +
                        cfg.confirmation().name +
                        "&lt;/TransactionConfirmStatus&gt;",
                "MoneyWallet.Reports.TransactionConfirmStatus"
            )
        }
        if (preferences.contains(ReportConfiguration.IncludeSubcategoriesName)) {
            fillContainer(
                builder,
                ReportConfiguration.IncludeSubcategoriesName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.includeSubcategories()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (preferences.contains(ReportConfiguration.SplitCategoriesName)) {
            fillContainer(
                builder,
                ReportConfiguration.SplitCategoriesName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.splitCategories()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (preferences.contains(ReportConfiguration.SplitProjectsName)) {
            fillContainer(
                builder,
                ReportConfiguration.SplitProjectsName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.splitProjects()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
    }

    private fun backupTransactionFieldsOrder(context: Context, dao: OptionDao) {
        val preferences =
            context.getSharedPreferences(TRANSACTION_FIELDS_ORDER_CONTAINER, Context.MODE_PRIVATE)
        var fieldsOrder = dao.find("container_transactiobeditfieldsorder")
        val all = preferences.all
        val count = all.size
        if (count > 0) {
            if (fieldsOrder == null) {
                fieldsOrder = Option()
                fieldsOrder.name = "container_transactiobeditfieldsorder"
            }
            //
            val builder = StringBuilder(
                "<?xml version=\"1.0\" encoding=\"utf-16\"?>" +
                        "<ArrayOfContainerValue xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\">"
            )
            for (fieldName in all.keys) {
                fillContainer(
                    builder,
                    fieldName,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                            "&lt;int&gt;" + preferences.getInt(fieldName, 0) + "&lt;/int&gt;",
                    "System.Int32"
                )
            }
            builder.append("</ArrayOfContainerValue>")
            //
            fieldsOrder.value = builder.toString()
            if (fieldsOrder.id.isEmpty()) {
                dao.add(fieldsOrder)
            } else {
                dao.update(fieldsOrder)
            }
        } else if (fieldsOrder != null) {
            dao.remove(fieldsOrder)
        }
    }

    private fun fillContainer(builder: StringBuilder, name: String, value: String, type: String) {
        builder.appendLine("<ContainerValue>")
            .appendLine(tagValue("Name", name))
            .appendLine(tagValue("Value", value))
            .appendLine(tagValue("ValueType", type))
            .appendLine("</ContainerValue>")
    }

    private fun tagValue(tagName: String, value: String): String =
        "<$tagName>$value</$tagName>"

    private fun uuidList(values: List<UUID>?): String =
        StringBuilder().apply {
            appendLine("&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;")
            appendLine("&lt;ArrayOfGuid xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns:xsd=\"http://www.w3.org/2001/XMLSchema\"&gt;")
            for (id in values!!) {
                appendLine("&lt;guid&gt;")
                appendLine(id.asString())
                appendLine("&lt;/guid&gt;")
            }
            appendLine("&lt;/ArrayOfGuid&gt;")
        }.toString()

    private fun backupContainers(context: Context, dao: OptionDao) {
        val containers: MutableList<String?> = ArrayList()
        var option = dao.find("containers")

        //Transaction fields order
        val fieldsOrderPrefs =
            context.getSharedPreferences(TRANSACTION_FIELDS_ORDER_CONTAINER, Context.MODE_PRIVATE)
        if (fieldsOrderPrefs.all.isNotEmpty()) {
            containers.add("TransactiobEditFieldsOrder")
        }
        //Standard reports
        val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
        if (prefsDir.exists() && prefsDir.isDirectory) {
            val list = prefsDir.list()
            if (list != null) {
                for (prefsFileName in list) {
                    val prefsFileName1 =
                        prefsFileName.substring(0, prefsFileName.lastIndexOf(".xml") - 1)
                    if (prefsFileName1.startsWith("Report_") && prefsFileName1.endsWith("_Default")) {
                        containers.add(prefsFileName1)
                    }
                }
            }
        }
        //Custom reports
        val customReportsPrefs =
            context.getSharedPreferences(CUSTOM_REPORTS_CONTAINER, Context.MODE_PRIVATE)
        for (i in 0 until customReportsPrefs.getInt("Count", 0)) {
            var reportType = customReportsPrefs.getString("Class$i", "")
            reportType = getReportExternalClassName(reportType)
            if (reportType.isNullOrBlank()) continue
            val customReportContainer =
                "Report_" + reportType + "_" + customReportsPrefs.getString("ConfigName$i", "")
            containers.add(customReportContainer)
        }
        if (containers.isNotEmpty()) {
            if (option == null) {
                option = Option("containers", containers.joinToString(","))
                dao.add(option)
            } else {
                option.value = containers.joinToString(",")
                dao.update(option)
            }
        } else if (option != null) {
            dao.remove(option)
        }
    }
}
