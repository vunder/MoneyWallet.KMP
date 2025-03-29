package ru.alexeystarchikov.moneywallet.helpers

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.xml.sax.InputSource
import ru.alexeystarchikov.moneywallet.dao.IdReferenceDao
import ru.alexeystarchikov.moneywallet.dao.OptionDao
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Option
import ru.alexeystarchikov.moneywallet.reports.InMemorySharedPreferences
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.models.ConfirmStatus
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportDescriptor
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
import java.io.StringReader
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.uuid.Uuid

object PreferencesHelper {
    // Containers
    const val CUSTOM_REPORTS_CONTAINER = "CustomReports"

    private const val APPLICATION_PREFIX = "application."

    suspend fun restoreValues(
        storageProvider: CustomReportStorageProvider,
        options: List<Option>,
        database: IdReferenceDao,
        preferencesToRestore: List<PreferenceBackupRestore>,
        dashboardStorage: DashboardTotalsStorage
    ) {
        // Removing custom reports
        val customReportsContainer = storageProvider.get()
        customReportsContainer.edit { it.clear() }

        for ((_, name, value) in options) {
            when (name.lowercase(Locale.getDefault())) {
                "customreports" -> restoreCustomReports(
                    preferences = customReportsContainer,
                    preferencesFactory = storageProvider::get,
                    xmlString = value!!,
                    options = options,
                    database = database
                )

                APPLICATION_PREFIX + "containers" -> restoreDefaultReports(
                    preferencesFactory = storageProvider::get,
                    containers = value,
                    options = options,
                    database = database
                )
            }
        }
        for (p in preferencesToRestore) {
            try {
                p.restore(options)
            } catch (ex: Throwable) {
                CrashesHelper.logError(ex, "PreferenceHelper.restoreValues.restore-preferences")
            }
        }
        // Removing review data
        dashboardStorage.reset()
    }

    private suspend fun restoreCustomReports(
        preferences: DataStore<Preferences>,
        preferencesFactory: (String) -> DataStore<Preferences>,
        xmlString: String,
        options: List<Option>,
        database: IdReferenceDao
    ) {
        val factory = DocumentBuilderFactory.newInstance()
        val configs = ArrayList<Pair<ReportDescriptor, String>>()
        try {
            val builder = factory.newDocumentBuilder()
            val dom = withContext(Dispatchers.IO) {
                builder.parse(InputSource(StringReader(xmlString)))
            }
            val root = dom.documentElement
            val parentNodes = root.childNodes
            preferences.edit { prefsEditor ->
                prefsEditor.clear()
                var index = 0
                for (i in 0 until parentNodes.length) {
                    val parentNode = parentNodes.item(i)
                    val reportInfoNodes = parentNode.childNodes
                    var configName = ""
                    var name = ""
                    var description = ""
                    var className = ""
                    var reportType: String? = ""
                    for (j in 0 until reportInfoNodes.length) {
                        val childNode = reportInfoNodes.item(j)
                        val value = childNode.textContent
                        when (childNode.nodeName) {
                            "ConfigName" -> configName = value
                            "Description" -> description = value
                            "Name" -> name = value
                            "ReportType" -> {
                                className = value
                                reportType = getReportClassType(value)
                            }
                        }
                    }
                    if (name.isNotBlank() && configName.isNotBlank() && !reportType.isNullOrBlank()) {
                        val descriptor = ReportDescriptor(
                            type = ReportClassType.valueOf(reportType),
                            config = configName,
                            name = name,
                            description = description,
                            order = index++
                        )
                        prefsEditor[stringPreferencesKey("${reportType}_$configName")] =
                            Json.encodeToString(descriptor)
                        configs.add(descriptor to className)
                    }
                }
            }
        } catch (e: Exception) {
            val properties = hashMapOf(
                "Source" to "PreferencesHelper.restoreCustomReports",
                "xmlString" to xmlString
            )
            CrashesHelper.logError(e, properties)
        }
        if (configs.isNotEmpty()) {
            for (config in configs) {
                options.find {
                    it.name.equals(
                        "container_report_${config.second}_${config.first.config}",
                        true
                    )
                }
                    ?.let {
                        val reportPreferencesName = String.format(
                            "Report_%s_%s",
                            config.first.type,
                            config.first.config
                        )
                        val reportPreferences = preferencesFactory(reportPreferencesName)
                        processReportConfiguration(reportPreferences, it.value!!, database)
                    }
            }
        }
    }

    private suspend fun processReportConfiguration(
        preferences: DataStore<Preferences>,
        preferencesXmlString: String,
        database: IdReferenceDao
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
                    getReferences = { p1, p2 ->
                        database.getReferences(p1, p2.map { x -> x.toInt() })
                            .map { it.syncId }
                    },
                    xmlString,
                    "Accounts",
                    "Account"
                )
                xmlString = PreferenceMigration9.patchReportXmlList(
                    getReferences = { p1, p2 ->
                        database.getReferences(p1, p2.map { x -> x.toInt() })
                            .map { it.syncId }
                    },
                    xmlString,
                    "Categories",
                    "Category"
                )
                xmlString = PreferenceMigration9.patchReportXmlList(
                    getReferences = { p1, p2 ->
                        database.getReferences(p1, p2.map { x -> x.toInt() })
                            .mapNotNull { it.syncId }
                    },
                    xmlString,
                    "Projects",
                    "Project"
                )
                xmlString = PreferenceMigration9.patchReportXmlList(
                    getReferences = { p1, p2 ->
                        database.getReferences(p1, p2.map { x -> x.toInt() })
                            .mapNotNull { it.syncId }
                    },
                    xmlString,
                    "Receivers",
                    "Receiver"
                )
                xmlString = PreferenceMigration9.patchReportXmlId(
                    getId = { p1, p2 -> database.get(p1, p2) },
                    xmlString,
                    "CurrencyID",
                    "Currency"
                )
                xmlString = PreferenceMigration9.patchReportXmlId(
                    getId = { p1, p2 -> database.get(p1, p2) },
                    xmlString,
                    "AccountID",
                    "Account"
                )
            }
        }

        preferences.edit { editor ->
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
                            ReportConfiguration.DateRangeName ->
                                editor[intPreferencesKey(name)] =
                                    ReportDateRange.valueOf(valueRoot.textContent).ordinal

                            ReportConfiguration.DateRangeStartName, ReportConfiguration.DateRangeEndName ->
                                editor[stringPreferencesKey(name)] =
                                    valueRoot.textContent.replace("Z$".toRegex(), "+0000")

                            ReportConfiguration.AccountsName, ReportConfiguration.CategoriesName, ReportConfiguration.ProjectsName, ReportConfiguration.ReceiversName, ReportConfiguration.TagsName -> {
                                val set = ArrayList<String>()
                                val nodeList = valueRoot.childNodes
                                var k = 0
                                while (k < nodeList.length) {
                                    val content = nodeList.item(k).textContent
                                    try {
                                        Uuid.parse(content)
                                        set.add(content)
                                    } catch (ignored: IllegalArgumentException) {
                                    }
                                    ++k
                                }
                                editor[stringPreferencesKey(name)] = set.joinToString(",")
                            }

                            ReportConfiguration.CurrencyIdName, ReportConfiguration.AccountIdName -> {
                                val v = when (valueRoot.textContent) {
                                    null, "null" -> emptyGuid()
                                    else -> valueRoot.textContent.toUUID()
                                }
                                if (v.isEmpty())
                                    editor -= stringPreferencesKey(name)
                                else
                                    editor[stringPreferencesKey(name)] = v.asString()
                            }

                            ReportConfiguration.ReportFrequencyName ->
                                editor[intPreferencesKey(name)] =
                                    ReportFrequency.valueOf(valueRoot.textContent).ordinal

                            ReportConfiguration.YearStartMonthName ->
                                editor[intPreferencesKey(name)] =
                                    Integer.parseInt(valueRoot.textContent)

                            ReportConfiguration.IncludeSubcategoriesName, ReportConfiguration.SplitCategoriesName, ReportConfiguration.SplitProjectsName, ReportConfiguration.IncludeEmptyReceiverName, ReportConfiguration.IncludeEmptyCategoryName, ReportConfiguration.IncludeEmptyProjectName, ReportConfiguration.WithoutTagsName ->
                                editor[booleanPreferencesKey(name)] =
                                    java.lang.Boolean.parseBoolean(valueRoot.textContent)

                            ReportConfiguration.ConfirmStatusName ->
                                editor[intPreferencesKey(name)] =
                                    ConfirmStatus.valueOf(valueRoot.textContent).ordinal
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
        }
    }

    private suspend fun restoreDefaultReports(
        preferencesFactory: (String) -> DataStore<Preferences>,
        containers: String?,
        options: List<Option>,
        database: IdReferenceDao
    ) {
        for (containerName in containers!!.split(",".toRegex()).toTypedArray()) {
            if (containerName.startsWith("Report_") && containerName.endsWith("_Default")) {
                options.find { it.name.startsWith("container_$containerName", true) }
                    ?.let { option ->
                        val reportType = getReportClassType(
                            containerName.replace("Report_", "").replace("_Default", "")
                        ) ?: return@let

                        val prefsName = String.format(
                            "Report_%s_%s",
                            reportType,
                            "Default"
                        )
                        val prefs = preferencesFactory(prefsName)

                        processReportConfiguration(prefs, option.value!!, database)
                    }
            }
        }
    }

    private fun getReportClassType(className: String): String? =
        when (className) {
            "MoneyWallet.Reports.ViewModel.AccountBalanceViewModel" -> ReportClassType.AccountBalance.name
            "MoneyWallet.Reports.ViewModel.DailyExpensesViewModel" -> ReportClassType.DailyExpenses.name
            "MoneyWallet.Reports.ViewModel.DynamicsInCategoriesViewModel" -> ReportClassType.DynamicsInCategories.name
            "MoneyWallet.Reports.ViewModel.ExpenseCategoriesViewModel" -> ReportClassType.ExpenseCategory.name
            "MoneyWallet.Reports.ViewModel.IncomeCategoriesViewModel" -> ReportClassType.IncomeCategory.name
            "MoneyWallet.Reports.ViewModel.NetWorthViewModel" -> ReportClassType.NetWorth.name
            "MoneyWallet.Reports.ViewModel.ProfitAndLossViewModel" -> ReportClassType.ProfitAndLoss.name
            "MoneyWallet.Reports.ViewModel.ProjectsReportViewModel" -> ReportClassType.Projects.name
            "MoneyWallet.Reports.ViewModel.ReceiversViewModel" -> ReportClassType.Receivers.name
            "MoneyWallet.Reports.ViewModel.TagsViewModel" -> ReportClassType.Tags.name
            else -> null
        }

    private fun getReportExternalClassName(reportType: String?): String? {
        return when (reportType) {
            ReportClassType.AccountBalance.name -> "MoneyWallet.Reports.ViewModel.AccountBalanceViewModel"
            ReportClassType.DailyExpenses.name -> "MoneyWallet.Reports.ViewModel.DailyExpensesViewModel"
            ReportClassType.DynamicsInCategories.name -> "MoneyWallet.Reports.ViewModel.DynamicsInCategoriesViewModel"
            ReportClassType.ExpenseCategory.name -> "MoneyWallet.Reports.ViewModel.ExpenseCategoriesViewModel"
            ReportClassType.IncomeCategory.name -> "MoneyWallet.Reports.ViewModel.IncomeCategoriesViewModel"
            ReportClassType.NetWorth.name -> "MoneyWallet.Reports.ViewModel.NetWorthViewModel"
            ReportClassType.ProfitAndLoss.name -> "MoneyWallet.Reports.ViewModel.ProfitAndLossViewModel"
            ReportClassType.Projects.name -> "MoneyWallet.Reports.ViewModel.ProjectsReportViewModel"
            ReportClassType.Receivers.name -> "MoneyWallet.Reports.ViewModel.ReceiversViewModel"
            ReportClassType.Tags.name -> "MoneyWallet.Reports.ViewModel.TagsViewModel"
            else -> null
        }
    }

    suspend fun backupValues(
        reportEnumerator: ReportEnumerator,
        storageProvider: CustomReportStorageProvider,
        preferencesToBackup: List<PreferenceBackupRestore>,
        dao: OptionDao
    ) {
        dao.clean()
        for (p in preferencesToBackup) {
            p.backup().forEach { dao.addOption(it.copy(id = Uuid.new())) }
        }

        //Reports
        backupStandardReportSettings(reportEnumerator, storageProvider, dao)
        backupCustomReportSettings(reportEnumerator, storageProvider, dao)
        //Containers
        backupContainers(reportEnumerator, storageProvider, dao)
    }

    private suspend fun backupStandardReportSettings(
        reportEnumerator: ReportEnumerator,
        storageProvider: CustomReportStorageProvider,
        dao: OptionDao
    ) {
        for (report in reportEnumerator.getStandardReports()) {
            val reportPrefs = storageProvider.get(
                String.format(
                    "Report_%s_%s",
                    report.reportType.name,
                    "Default"
                )
            ).data.first()

            if (reportPrefs.asMap().isEmpty()) continue
            val configBuilder = StringBuilder(
                """<?xml version="1.0" encoding="utf-16"?>
<ArrayOfContainerValue xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xmlns:xsd="http://www.w3.org/2001/XMLSchema">"""
            )
            backupReportPreferences(reportPrefs, configBuilder)
            configBuilder.append("</ArrayOfContainerValue>")
            //Сохраняем параметры конректного отчета
            val reportClassName = getReportExternalClassName(report.reportType.name) ?: continue
            val containerName =
                "container_report_" + reportClassName.lowercase(Locale.getDefault())
            var reportOptions = dao.find(containerName)
            if (reportOptions == null) {
                reportOptions = Option()
                reportOptions.name = containerName
            }
            reportOptions.value = configBuilder.toString()
            if (reportOptions.id.isEmpty()) {
                dao.addOption(reportOptions.apply { id = Uuid.new() })
            } else {
                dao.update(reportOptions)
            }
        }
    }

    private suspend fun backupCustomReportSettings(
        reportEnumerator: ReportEnumerator,
        storageProvider: CustomReportStorageProvider,
        dao: OptionDao,
    ) {
        val customReports = reportEnumerator.customReports.first()
        var reports = dao.find("customreports")
        if (customReports.isNotEmpty()) {
            if (reports == null) {
                reports = Option()
                reports.name = "customreports"
            }
            //
            val count = customReports.size
            val builder = StringBuilder(
                "<?xml version=\"1.0\" encoding=\"utf-16\"?>" +
                        "<ArrayOfReportInfo xmlns:i=\"http://www.w3.org/2001/XMLSchema-instance\" xmlns=\"http://schemas.datacontract.org/2004/07/MoneyWallet.Reports.Model\">"
            )
            for (customReport in customReports) {
                val reportType = customReport.reportType.name
                val reportClass = getReportExternalClassName(reportType) ?: continue
                val configName = customReport.configName
                val description = customReport.description
                val reportName = customReport.name
                builder
                    .append("<ReportInfo>")
                    .append("<ConfigName>")
                    .append(configName)
                    .append("</ConfigName>")
                if (description.isNotBlank()) {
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
                    .append(reportClass)
                    .append("</ReportType>")
                    .append("</ReportInfo>")
                //Записываем параметры конкретного отчета
                val configBuilder = StringBuilder(
                    """<?xml version="1.0" encoding="utf-16"?>
<ArrayOfContainerValue xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xmlns:xsd="http://www.w3.org/2001/XMLSchema">"""
                )
                val customReportPrefs = storageProvider.get(
                    String.format(
                        "Report_%s_%s",
                        reportType,
                        configName
                    )
                ).data.first()
                backupReportPreferences(customReportPrefs, configBuilder)
                configBuilder.append("</ArrayOfContainerValue>")
                //Сохраняем параметры конректного отчета
                if (configName.isNullOrBlank()) continue
                val containerName = String.format(
                    "container_report_%s_%s",
                    reportClass.lowercase(Locale.getDefault()),
                    configName.lowercase(Locale.getDefault())
                )
                var reportOptions = dao.find(containerName)
                if (reportOptions == null) {
                    reportOptions = Option()
                    reportOptions.name = containerName
                }
                reportOptions.value = configBuilder.toString()
                if (reportOptions.id.isEmpty()) {
                    dao.addOption(reportOptions.apply { id = Uuid.new() })
                } else {
                    dao.update(reportOptions)
                }
            }
            builder.append("</ArrayOfReportInfo>")
            //
            if (count > 0) {
                reports.value = builder.toString()
                if (reports.id.isEmpty()) {
                    dao.addOption(reports.apply { id = Uuid.new() })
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

    private fun backupReportPreferences(
        preferences: Preferences,
        builder: StringBuilder
    ) {
        val inMemorySharedPreferences = InMemorySharedPreferences.fromPreferences(preferences)
        val cfg = ReportConfiguration(inMemorySharedPreferences)
        if (inMemorySharedPreferences.contains(ReportConfiguration.DateRangeName)) {
            fillContainer(
                builder,
                ReportConfiguration.DateRangeName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;&lt;ReportDateRange&gt;" +
                        cfg.getDateRange(ReportDateRange.Months3).name +
                        "&lt;/ReportDateRange&gt;",
                "MoneyWallet.Reports.ReportDateRange"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.DateRangeStartName)) {
            fillContainer(
                builder,
                ReportConfiguration.DateRangeStartName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;&lt;dateTime&gt;" +
                        inMemorySharedPreferences.getString(
                            ReportConfiguration.DateRangeStartName,
                            ""
                        ) +
                        "&lt;/dateTime&gt;",
                "System.DateTime"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.DateRangeEndName)) {
            fillContainer(
                builder,
                ReportConfiguration.DateRangeEndName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;&lt;dateTime&gt;" +
                        inMemorySharedPreferences.getString(
                            ReportConfiguration.DateRangeEndName,
                            ""
                        ) +
                        "&lt;/dateTime&gt;",
                "System.DateTime"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.AccountsName)) {
            fillContainer(
                builder,
                ReportConfiguration.AccountsName,
                uuidList(cfg.accounts),
                "System.Guid[]"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.CurrencyIdName)) {
            fillContainer(
                builder,
                ReportConfiguration.CurrencyIdName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;guid&gt;" + cfg.currencyId + "&lt;/guid&gt;",
                "System.Guid"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.ReportFrequencyName)) {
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
        if (inMemorySharedPreferences.contains(ReportConfiguration.YearStartMonthName)) {
            fillContainer(
                builder,
                ReportConfiguration.YearStartMonthName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;int&gt;" +
                        cfg.yearStartMonth.monthNumber +
                        "&lt;/int&gt;",
                "System.Int32"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.CategoriesName)) {
            fillContainer(
                builder,
                ReportConfiguration.CategoriesName,
                uuidList(cfg.categories),
                "System.Guid[]"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.ReceiversName)) {
            fillContainer(
                builder,
                ReportConfiguration.ReceiversName,
                uuidList(cfg.receivers),
                "System.Guid[]"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.ProjectsName)) {
            fillContainer(
                builder,
                ReportConfiguration.ProjectsName,
                uuidList(cfg.projects),
                "System.Guid[]"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.TagsName)) {
            fillContainer(
                builder,
                ReportConfiguration.TagsName,
                uuidList(cfg.tags),
                "System.Guid[]"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.AccountIdName)) {
            fillContainer(
                builder,
                ReportConfiguration.AccountIdName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;guid&gt;" + cfg.accountId.asString() + "&lt;/guid&gt;",
                "System.Guid"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.IncludeEmptyCategoryName)) {
            fillContainer(
                builder,
                ReportConfiguration.IncludeEmptyCategoryName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.considerEmptyCategory()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.IncludeEmptyProjectName)) {
            fillContainer(
                builder,
                ReportConfiguration.IncludeEmptyProjectName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.considerEmptyProject()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.WithoutTagsName)) {
            fillContainer(
                builder,
                ReportConfiguration.WithoutTagsName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.considerEmptyProject()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.IncludeEmptyReceiverName)) {
            fillContainer(
                builder,
                ReportConfiguration.IncludeEmptyReceiverName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.considerEmptyReceiver()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.ConfirmStatusName)) {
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
        if (inMemorySharedPreferences.contains(ReportConfiguration.IncludeSubcategoriesName)) {
            fillContainer(
                builder,
                ReportConfiguration.IncludeSubcategoriesName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.includeSubcategories()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.SplitCategoriesName)) {
            fillContainer(
                builder,
                ReportConfiguration.SplitCategoriesName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.splitCategories()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (inMemorySharedPreferences.contains(ReportConfiguration.SplitProjectsName)) {
            fillContainer(
                builder,
                ReportConfiguration.SplitProjectsName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.splitProjects()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
    }

    fun fillContainer(builder: StringBuilder, name: String, value: String, type: String) {
        builder.appendLine("<ContainerValue>")
            .appendLine(tagValue("Name", name))
            .appendLine(tagValue("Value", value))
            .appendLine(tagValue("ValueType", type))
            .appendLine("</ContainerValue>")
    }

    private fun tagValue(tagName: String, value: String): String =
        "<$tagName>$value</$tagName>"

    private fun uuidList(values: List<Uuid>?): String =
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

    private suspend fun backupContainers(
        reportEnumerator: ReportEnumerator,
        storageProvider: CustomReportStorageProvider,
        dao: OptionDao
    ) {
        val containers = ArrayList<String?>()
        var option = dao.find("containers")

        //Transaction fields order
        if (dao.find("container_transactiobeditfieldsorder") != null) {
            containers.add("TransactiobEditFieldsOrder")
        }
        //Standard reports
        val standardReports = reportEnumerator.getStandardReports()
        for (report in standardReports) {
            val preferences =
                storageProvider.get("Report_${report.reportType.name}_Default").data.first()
            if (preferences.asMap().isEmpty())
                continue
            val reportType = getReportExternalClassName(report.reportType.name)
            containers.add("Report_${reportType}_Default")
        }
        //Custom reports
        val customReports = reportEnumerator.customReports.first()
        containers.addAll(customReports.map {
            val reportType = getReportExternalClassName(it.reportType.name)
            "Report_${reportType}_${it.configName}"
        })
        if (containers.isNotEmpty()) {
            if (option == null) {
                option = Option(
                    id = Uuid.new(),
                    name = "containers",
                    value = containers.joinToString(",")
                )
                dao.addOption(option)
            } else {
                option.value = containers.joinToString(",")
                dao.update(option)
            }
        } else if (option != null) {
            dao.remove(option)
        }
    }
}
