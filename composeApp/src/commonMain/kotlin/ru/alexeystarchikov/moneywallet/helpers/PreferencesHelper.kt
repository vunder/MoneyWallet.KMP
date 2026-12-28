package ru.alexeystarchikov.moneywallet.helpers

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Document
import com.fleeksoft.ksoup.parser.Parser
import kotlinx.coroutines.flow.first
import kotlinx.datetime.number
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.IdReferenceDao
import ru.alexeystarchikov.moneywallet.dao.OptionDao
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.models.Option
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.ReportConfigurationImpl
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.models.ConfirmStatus
import ru.alexeystarchikov.moneywallet.reports.models.ReportDateRange
import ru.alexeystarchikov.moneywallet.reports.models.ReportDescriptor
import ru.alexeystarchikov.moneywallet.reports.models.ReportFrequency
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
        dashboardStorage: DashboardTotalsStorage,
        crashLogger: CrashLogger
    ) {
        // Removing custom reports
        val customReportsContainer = storageProvider.get()
        customReportsContainer.edit { it.clear() }

        for ((_, name, value) in options) {
            when (name.lowercase()) {
                "customreports" -> restoreCustomReports(
                    preferences = customReportsContainer,
                    preferencesFactory = storageProvider::get,
                    xmlString = value!!,
                    options = options,
                    database = database,
                    crashLogger = crashLogger
                )

                APPLICATION_PREFIX + "containers" -> restoreDefaultReports(
                    preferencesFactory = storageProvider::get,
                    containers = value,
                    options = options,
                    database = database,
                    crashLogger = crashLogger
                )

                "reports_order" -> restoreStandardReportsOrder(
                    value = value ?: "",
                    reportsOrderStorage = storageProvider.get("reports_order")
                )
            }
        }
        for (p in preferencesToRestore) {
            try {
                p.restore(options)
            } catch (ex: Throwable) {
                crashLogger.logError(ex, "PreferenceHelper.restoreValues.restore-preferences")
            }
        }
        // Removing review data
        dashboardStorage.reset(skipUpdate = true)
    }

    private suspend fun restoreCustomReports(
        preferences: DataStore<Preferences>,
        preferencesFactory: (String) -> DataStore<Preferences>,
        xmlString: String,
        options: List<Option>,
        database: IdReferenceDao,
        crashLogger: CrashLogger
    ) {
        val configs = ArrayList<Pair<ReportDescriptor, String>>()
        try {
            val parser = Parser.xmlParser()
            val dom: Document = Ksoup.parse(xmlString, parser = parser)
            val root = dom.root()
            val parentNodes = root.getElementsByTag("ReportInfo")
            preferences.edit { prefsEditor ->
                prefsEditor.clear()
                var index = 0
                for (i in 0 until parentNodes.size) {
                    val parentNode = parentNodes.get(i)
                    val reportInfoNodes = parentNode.children()
                    var configName = ""
                    var name = ""
                    var description = ""
                    var className = ""
                    var reportType: String? = ""
                    for (j in 0 until reportInfoNodes.size) {
                        val childNode = reportInfoNodes.get(j)
                        val value = childNode.text()
                        when (childNode.nodeName()) {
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
            crashLogger.logError(e, properties)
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
                        val reportPreferencesName =
                            "Report_${config.first.type}_${config.first.config}"
                        val reportPreferences = preferencesFactory(reportPreferencesName)
                        processReportConfiguration(
                            reportPreferences,
                            it.value!!,
                            database,
                            crashLogger
                        )
                    }
            }
        }
    }

    private suspend fun processReportConfiguration(
        preferences: DataStore<Preferences>,
        preferencesXmlString: String,
        database: IdReferenceDao,
        crashLogger: CrashLogger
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
                            .map { it.syncId }
                    },
                    xmlString,
                    "Projects",
                    "Project"
                )
                xmlString = PreferenceMigration9.patchReportXmlList(
                    getReferences = { p1, p2 ->
                        database.getReferences(p1, p2.map { x -> x.toInt() })
                            .map { it.syncId }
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
            try {
                val parser = Parser.xmlParser()
                val dom: Document = Ksoup.parse(xmlString, parser = parser)

                val root = dom.root()
                val parentNodes = root.getElementsByTag("ContainerValue")
                for (i in 0 until parentNodes.size) {
                    val containerNode = parentNodes.get(i)
                    var name: String? = null
                    var value: String? = null
                    val containerItems = containerNode.children()
                    for (j in 0 until containerItems.size) {
                        val node = containerItems.get(j)
                        if (node.nodeName() == "Name") {
                            name = node.text()
                        } else if (node.nodeName() == "Value") {
                            value = node.text()
                        }
                    }
                    if (!name.isNullOrBlank() && !value.isNullOrBlank()) {
                        val valueDom: Document = Ksoup.parse(value, parser = Parser.xmlParser())
                        val valueRoot = valueDom.root().child(0)
                        when (name) {
                            ReportConfiguration.DateRangeName ->
                                editor[intPreferencesKey(name)] =
                                    ReportDateRange.valueOf(valueRoot.text()).ordinal

                            ReportConfiguration.DateRangeStartName, ReportConfiguration.DateRangeEndName ->
                                editor[stringPreferencesKey(name)] =
                                    valueRoot.text().replace("Z$".toRegex(), "+0000")

                            ReportConfiguration.AccountsName, ReportConfiguration.CategoriesName, ReportConfiguration.ProjectsName, ReportConfiguration.ReceiversName, ReportConfiguration.TagsName -> {
                                val set = HashSet<String>()
                                val nodeList = valueRoot.children()
                                var k = 0
                                while (k < nodeList.size) {
                                    val content = nodeList.get(k).text()
                                    try {
                                        Uuid.parse(content)
                                        set.add(content)
                                    } catch (_: IllegalArgumentException) {
                                    }
                                    ++k
                                }
                                editor[stringSetPreferencesKey(name)] = set
                            }

                            ReportConfiguration.CurrencyIdName, ReportConfiguration.AccountIdName -> {
                                val v = when (valueRoot.text()) {
                                    "", "null" -> emptyGuid()
                                    else -> valueRoot.text().toUUID()
                                }
                                if (v.isEmpty())
                                    editor -= stringPreferencesKey(name)
                                else
                                    editor[stringPreferencesKey(name)] = v.asString()
                            }

                            ReportConfiguration.ReportFrequencyName ->
                                editor[intPreferencesKey(name)] =
                                    ReportFrequency.valueOf(valueRoot.text()).ordinal

                            ReportConfiguration.YearStartMonthName ->
                                editor[intPreferencesKey(name)] = valueRoot.text().toInt()

                            ReportConfiguration.IncludeSubcategoriesName, ReportConfiguration.SplitCategoriesName, ReportConfiguration.SplitProjectsName, ReportConfiguration.SplitReceiversName, ReportConfiguration.IncludeEmptyReceiverName, ReportConfiguration.IncludeEmptyCategoryName, ReportConfiguration.IncludeEmptyProjectName, ReportConfiguration.WithoutTagsName ->
                                editor[booleanPreferencesKey(name)] = valueRoot.text().toBoolean()

                            ReportConfiguration.ConfirmStatusName ->
                                editor[intPreferencesKey(name)] =
                                    ConfirmStatus.valueOf(valueRoot.text()).ordinal
                        }
                    }
                }
            } catch (e: Exception) {
                val properties = hashMapOf(
                    "Source" to "PreferencesHelper.processReportConfiguration",
                    "preferencesXmlString" to preferencesXmlString
                )
                crashLogger.logError(e, properties)
            }
        }
    }

    private suspend fun restoreDefaultReports(
        preferencesFactory: (String) -> DataStore<Preferences>,
        containers: String?,
        options: List<Option>,
        database: IdReferenceDao,
        crashLogger: CrashLogger
    ) {
        for (containerName in containers!!.split(",".toRegex()).toTypedArray()) {
            if (containerName.startsWith("Report_") && containerName.endsWith("_Default")) {
                options.find { it.name.startsWith("container_$containerName", true) }
                    ?.let { option ->
                        val reportType = getReportClassType(
                            containerName.replace("Report_", "").replace("_Default", "")
                        ) ?: return@let

                        val prefsName = "Report_${reportType}_Default"
                        val prefs = preferencesFactory(prefsName)

                        processReportConfiguration(prefs, option.value!!, database, crashLogger)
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

    private suspend fun restoreStandardReportsOrder(
        value: String,
        reportsOrderStorage: DataStore<Preferences>
    ) {
        if (value.isBlank())
            return

        // Restore order
        val orderItems = value.split(',')
            .mapNotNull {
                val keyValue = it.split('=')
                if (keyValue.size < 2)
                    return@mapNotNull null

                keyValue[0] to keyValue[1].toInt()
            }
        reportsOrderStorage.edit { preferences ->
            orderItems.forEach { (k, v) ->
                preferences[intPreferencesKey(k)] = v
            }
        }
    }

    suspend fun backupValues(
        reportEnumerator: ReportEnumerator,
        storageProvider: CustomReportStorageProvider,
        preferencesToBackup: List<PreferenceBackupRestore>,
        dao: OptionDao,
        crashLogger: CrashLogger
    ) {
        dao.clean()
        for (p in preferencesToBackup) {
            p.backup().forEach { dao.addOption(it.copy(id = Uuid.new())) }
        }

        //Reports
        backupStandardReportSettings(reportEnumerator, storageProvider, dao, crashLogger)
        backupCustomReportSettings(reportEnumerator, storageProvider, dao, crashLogger)
        //Containers
        backupContainers(reportEnumerator, storageProvider, dao, crashLogger)
    }

    private suspend fun backupStandardReportSettings(
        reportEnumerator: ReportEnumerator,
        storageProvider: CustomReportStorageProvider,
        dao: OptionDao,
        crashLogger: CrashLogger
    ) {
        for (report in reportEnumerator.getStandardReports()) {
            val reportPrefs =
                storageProvider.get("Report_${report.reportType.name}_Default").data.first()

            if (reportPrefs.asMap().isEmpty()) continue
            val configBuilder = StringBuilder(
                """<?xml version="1.0" encoding="utf-16"?>
<ArrayOfContainerValue xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xmlns:xsd="http://www.w3.org/2001/XMLSchema">"""
            )
            backupReportPreferences(reportPrefs, configBuilder, crashLogger)
            configBuilder.append("</ArrayOfContainerValue>")
            //Сохраняем параметры конректного отчета
            val reportClassName = getReportExternalClassName(report.reportType.name) ?: continue
            val containerName =
                "container_report_" + reportClassName.lowercase()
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
        // Saving order
        val reportsOrderStorage = storageProvider.get("reports_order")
        backupStandardReportsOrder(reportsOrderStorage, dao)
    }

    private suspend fun backupStandardReportsOrder(
        reportsOrderStorage: DataStore<Preferences>,
        dao: OptionDao
    ) {
        val reportsOrderData = reportsOrderStorage.data.first()
        val orderString =
            reportsOrderData.asMap().map { "${it.key.name}=${it.value}" }.joinToString(",")
        if (orderString.isNotBlank()) {
            var option = dao.find("reports_order")
            if (option == null) {
                option = Option(name = "reports_order")
            }
            option.value = orderString
            if (option.id.isEmpty()) {
                dao.addOption(option.apply { id = Uuid.new() })
            } else {
                dao.update(option)
            }
        }
    }

    private suspend fun backupCustomReportSettings(
        reportEnumerator: ReportEnumerator,
        storageProvider: CustomReportStorageProvider,
        dao: OptionDao,
        crashLogger: CrashLogger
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
                val description = customReport.description.getText()
                val reportName = customReport.name.getText()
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
                val customReportPrefs =
                    storageProvider.get("Report_${reportType}_${configName}").data.first()
                backupReportPreferences(customReportPrefs, configBuilder, crashLogger)
                configBuilder.append("</ArrayOfContainerValue>")
                //Сохраняем параметры конректного отчета
                if (configName.isNullOrBlank()) continue
                val containerName =
                    "container_report_${reportClass.lowercase()}_${configName.lowercase()}"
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
        builder: StringBuilder,
        crashLogger: CrashLogger
    ) {
        val cfg = ReportConfigurationImpl(preferences.toMutablePreferences(), crashLogger)
        if (preferences.contains(stringPreferencesKey(ReportConfiguration.DateRangeName))) {
            fillContainer(
                builder,
                ReportConfiguration.DateRangeName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;&lt;ReportDateRange&gt;" +
                        cfg.getDateRange(ReportDateRange.Months3).name +
                        "&lt;/ReportDateRange&gt;",
                "MoneyWallet.Reports.ReportDateRange"
            )
        }
        if (preferences.contains(stringPreferencesKey(ReportConfiguration.DateRangeStartName))) {
            fillContainer(
                builder,
                ReportConfiguration.DateRangeStartName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;&lt;dateTime&gt;" +
                        (preferences[stringPreferencesKey(ReportConfiguration.DateRangeStartName)]
                            ?: "") +
                        "&lt;/dateTime&gt;",
                "System.DateTime"
            )
        }
        if (preferences.contains(stringPreferencesKey(ReportConfiguration.DateRangeEndName))) {
            fillContainer(
                builder,
                ReportConfiguration.DateRangeEndName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;&lt;dateTime&gt;" +
                        (preferences[stringPreferencesKey(ReportConfiguration.DateRangeEndName)]
                            ?: "") +
                        "&lt;/dateTime&gt;",
                "System.DateTime"
            )
        }
        if (preferences.contains(stringPreferencesKey(ReportConfiguration.AccountsName))) {
            fillContainer(
                builder,
                ReportConfiguration.AccountsName,
                uuidList(cfg.accounts),
                "System.Guid[]"
            )
        }
        if (preferences.contains(stringPreferencesKey(ReportConfiguration.CurrencyIdName))) {
            fillContainer(
                builder,
                ReportConfiguration.CurrencyIdName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;guid&gt;" + cfg.currencyId + "&lt;/guid&gt;",
                "System.Guid"
            )
        }
        if (preferences.contains(intPreferencesKey(ReportConfiguration.ReportFrequencyName))) {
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
        if (preferences.contains(intPreferencesKey(ReportConfiguration.YearStartMonthName))) {
            fillContainer(
                builder,
                ReportConfiguration.YearStartMonthName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;int&gt;" +
                        cfg.yearStartMonth.month.number +
                        "&lt;/int&gt;",
                "System.Int32"
            )
        }
        if (preferences.contains(stringPreferencesKey(ReportConfiguration.CategoriesName))) {
            fillContainer(
                builder,
                ReportConfiguration.CategoriesName,
                uuidList(cfg.categories),
                "System.Guid[]"
            )
        }
        if (preferences.contains(stringPreferencesKey(ReportConfiguration.ReceiversName))) {
            fillContainer(
                builder,
                ReportConfiguration.ReceiversName,
                uuidList(cfg.receivers),
                "System.Guid[]"
            )
        }
        cfg.projects?.let { projects ->
            fillContainer(
                builder,
                ReportConfiguration.ProjectsName,
                uuidList(projects),
                "System.Guid[]"
            )
        }
        cfg.tags?.let { tags ->
            fillContainer(
                builder,
                ReportConfiguration.TagsName,
                uuidList(tags),
                "System.Guid[]"
            )
        }
        cfg.accountId.let { accountId ->
            if (accountId.isNotEmpty()) {
                fillContainer(
                    builder,
                    ReportConfiguration.AccountIdName,
                    "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                            "&lt;guid&gt;" + accountId.asString() + "&lt;/guid&gt;",
                    "System.Guid"
                )
            }
        }
        if (preferences.contains(booleanPreferencesKey(ReportConfiguration.IncludeEmptyCategoryName))) {
            fillContainer(
                builder,
                ReportConfiguration.IncludeEmptyCategoryName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.considerEmptyCategory()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (preferences.contains(booleanPreferencesKey(ReportConfiguration.IncludeEmptyProjectName))) {
            fillContainer(
                builder,
                ReportConfiguration.IncludeEmptyProjectName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.considerEmptyProject()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (preferences.contains(booleanPreferencesKey(ReportConfiguration.WithoutTagsName))) {
            fillContainer(
                builder,
                ReportConfiguration.WithoutTagsName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.considerEmptyProject()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (preferences.contains(booleanPreferencesKey(ReportConfiguration.IncludeEmptyReceiverName))) {
            fillContainer(
                builder,
                ReportConfiguration.IncludeEmptyReceiverName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.considerEmptyReceiver()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (preferences.contains(intPreferencesKey(ReportConfiguration.ConfirmStatusName))) {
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
        if (preferences.contains(booleanPreferencesKey(ReportConfiguration.IncludeSubcategoriesName))) {
            fillContainer(
                builder,
                ReportConfiguration.IncludeSubcategoriesName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.includeSubcategories()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (preferences.contains(booleanPreferencesKey(ReportConfiguration.SplitCategoriesName))) {
            fillContainer(
                builder,
                ReportConfiguration.SplitCategoriesName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.splitCategories()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (preferences.contains(booleanPreferencesKey(ReportConfiguration.SplitProjectsName))) {
            fillContainer(
                builder,
                ReportConfiguration.SplitProjectsName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.splitProjects()) "true" else "false") + "&lt;/boolean&gt;",
                "System.Boolean"
            )
        }
        if (preferences.contains(booleanPreferencesKey(ReportConfiguration.SplitReceiversName))) {
            fillContainer(
                builder,
                ReportConfiguration.SplitReceiversName,
                "&lt;?xml version=\"1.0\" encoding=\"utf-16\"?&gt;" +
                        "&lt;boolean&gt;" + (if (cfg.splitReceivers()) "true" else "false") + "&lt;/boolean&gt;",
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
        dao: OptionDao,
        crashLogger: CrashLogger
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
