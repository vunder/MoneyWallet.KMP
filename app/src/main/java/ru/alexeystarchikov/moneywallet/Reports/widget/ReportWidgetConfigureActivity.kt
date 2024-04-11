package ru.alexeystarchikov.moneywallet.Reports.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.lifecycle.ViewModelProvider
import androidx.work.Data
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import com.maxkeppeker.sheets.core.models.base.rememberUseCaseState
import com.maxkeppeler.sheets.color.ColorDialog
import com.maxkeppeler.sheets.color.models.ColorConfig
import com.maxkeppeler.sheets.color.models.ColorSelection
import com.maxkeppeler.sheets.color.models.ColorSelectionMode
import com.maxkeppeler.sheets.color.models.SingleColor
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.widget.renders.BarChartRenderInterface
import ru.alexeystarchikov.moneywallet.Reports.widget.renders.LineChartRenderInterface
import ru.alexeystarchikov.moneywallet.Reports.widget.renders.PieChartRenderInterface
import ru.alexeystarchikov.moneywallet.accounts_list_widget.AccountsListWidget
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import javax.inject.Inject

@AndroidEntryPoint
class ReportWidgetConfigureActivity : ComposableActivityBase() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var glanceId: GlanceId

    override fun onSettingContent(savedInstanceState: Bundle?) {
        super.onSettingContent(savedInstanceState)

        // Set the result to CANCELED.  This will cause the widget host to cancel
        // out of the widget placement if the user presses the back button.
        setResult(RESULT_CANCELED)

        // Find the widget id from the intent.
        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
            ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // If this activity was started with an intent without an app widget ID, finish with an error.
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val manager = GlanceAppWidgetManager(this)
        glanceId = manager.getGlanceIdBy(appWidgetId)
    }

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
    @Composable
    override fun ScreenContent() {
        val viewModel = ViewModelProvider(this, viewModelFactory)[ReportsViewModel::class.java]
        viewModel.initialize(this)

        var className by remember { mutableStateOf("") }
        var config by remember { mutableStateOf<String?>(null) }
        var viewMode by remember { mutableIntStateOf(-1) }
        var backgroundColor by remember { mutableStateOf(Color.Transparent) }

        val reportsList by viewModel.reports.collectAsState()
        val reports = remember(reportsList) {
            reportsList
                .map {
                    val rendererClassName =
                        it.reportType.name.replace(".ViewModels.", ".widget.renders.")
                            .replace("ViewModel", "Render")
                    val clazz: Class<*>? = try {
                        Class.forName(rendererClassName)
                    } catch (e: ClassNotFoundException) {
                        null
                    }
                    it to clazz
                }
                .filter { it.second != null }
                .map { (presenter, clazz) -> presenter to clazz!! }
                .map { (presenter, clazz) ->
                    ReportItem(
                        presenter = presenter,
                        hasLine = LineChartRenderInterface::class.java.isAssignableFrom(clazz),
                        hasBar = BarChartRenderInterface::class.java.isAssignableFrom(clazz),
                        hasPie = PieChartRenderInterface::class.java.isAssignableFrom(clazz)
                    )
                }
        }
        var selectedReportItem by remember { mutableStateOf<ReportItem?>(null) }

        LaunchedEffect(reports) {
            val preferences = ReportWidget().getAppWidgetState<Preferences>(
                this@ReportWidgetConfigureActivity,
                glanceId
            )
            className = preferences[ReportWidget.CLASS_KEY] ?: ""
            config = preferences[ReportWidget.CONFIG_KEY]
            viewMode = preferences[ReportWidget.VIEW_TYPE_KEY] ?: 0
            preferences[AccountsListWidget.BACKGROUND_COLOR_KEY]?.let { color ->
                backgroundColor = Color(color)
            }
            selectedReportItem =
                reports.firstOrNull { it.presenter.reportType.name == className && it.presenter.configName == config }
                    ?.apply {
                        viewMode = this.verifyMode(viewMode)
                    }
        }

        val colorState = rememberUseCaseState(visible = false)
        ColorDialog(
            state = colorState,
            selection = ColorSelection(
                selectedColor = SingleColor(backgroundColor.toArgb()),
                onSelectColor = { backgroundColor = Color(it) },
                onSelectNone = { backgroundColor = Color.Transparent }
            ),
            config = ColorConfig(displayMode = ColorSelectionMode.CUSTOM)
        )

        Scaffold(
            topBar = {
                val coroutineScope = rememberCoroutineScope()
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = { Text(stringResource(id = R.string.widget_report_title)) },
                    actions = {
                        IconButton(onClick = { colorState.show() }) {
                            Icon(
                                Icons.Default.Colorize,
                                stringResource(id = R.string.widget_accounts_change_background_color)
                            )
                        }
                        IconButton(
                            enabled = selectedReportItem != null,
                            onClick = {
                                coroutineScope.launch {
                                    val glanceId =
                                        GlanceAppWidgetManager(this@ReportWidgetConfigureActivity).getGlanceIdBy(
                                            appWidgetId
                                        )
                                    updateAppWidgetState(
                                        this@ReportWidgetConfigureActivity,
                                        glanceId
                                    ) {
                                        it[ReportWidget.NAME_KEY] =
                                            selectedReportItem!!.presenter.name
                                        if (selectedReportItem!!.presenter.configName.isNullOrBlank())
                                            it.remove(ReportWidget.CONFIG_KEY)
                                        else
                                            it[ReportWidget.CONFIG_KEY] =
                                                selectedReportItem!!.presenter.configName!!
                                        it[ReportWidget.CLASS_KEY] =
                                            selectedReportItem!!.presenter.reportType.name
                                        it[ReportWidget.VIEW_TYPE_KEY] = viewMode
                                        if (backgroundColor != Color.Transparent) {
                                            it[AccountsListWidget.BACKGROUND_COLOR_KEY] =
                                                backgroundColor.toArgb()
                                        } else {
                                            it.remove(AccountsListWidget.BACKGROUND_COLOR_KEY)
                                        }
                                    }

                                    launchReportUpdater(
                                        this@ReportWidgetConfigureActivity,
                                        appWidgetId
                                    )

                                    val resultValue = Intent()
                                        .putExtra(
                                            AppWidgetManager.EXTRA_APPWIDGET_ID,
                                            appWidgetId
                                        )
                                    setResult(RESULT_OK, resultValue)
                                    finish()
                                }
                            }
                        ) {
                            Icon(Icons.Default.Save, stringResource(id = R.string.dialog_save))
                        }
                    }
                )
            }
        ) { contentPadding ->
            val customReports =
                remember(reports) { reports.filter { !it.presenter.configName.isNullOrBlank() } }
            val standardReports =
                remember(reports) { reports.filter { it.presenter.configName.isNullOrBlank() } }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .background(color = backgroundColor)
            ) {
                if (customReports.isNotEmpty()) {
                    stickyHeader {
                        GroupHeader(stringResource(id = R.string.reports_group_custom))
                    }
                    items(customReports, key = { it.presenter.configName ?: "" }) {
                        ReportsListWidgetItem(
                            name = it.presenter.name,
                            description = it.presenter.description ?: "",
                            mode = viewMode,
                            selected = selectedReportItem == it,
                            onClick = {
                                selectedReportItem = it
                                viewMode = it.verifyMode(0)
                            },
                            onChangeMode = {
                                viewMode = it.verifyMode((viewMode + 1) % 3)
                            }
                        )
                    }
                }
                stickyHeader {
                    GroupHeader(stringResource(id = R.string.reports_group_standard))
                }
                items(standardReports, key = { it.presenter.reportType.name + it.presenter.configName }) {
                    ReportsListWidgetItem(
                        name = it.presenter.name,
                        description = it.presenter.description ?: "",
                        mode = viewMode,
                        selected = selectedReportItem == it,
                        onClick = {
                            selectedReportItem = it
                            viewMode = it.verifyMode(0)
                        },
                        onChangeMode = {
                            viewMode = it.verifyMode((viewMode + 1) % 3)
                        }
                    )
                }
            }
        }
    }

    @Composable
    fun GroupHeader(text: String) {
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .background(color = MaterialTheme.colorScheme.primary)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            text = text,
            fontSize = 26.sp,
            color = MaterialTheme.colorScheme.inverseOnSurface,
            textAlign = TextAlign.Center
        )
    }

    @Immutable
    data class ReportItem(
        val presenter: ReportPresenter,
        val hasLine: Boolean,
        val hasBar: Boolean,
        val hasPie: Boolean
    ) {
        fun verifyMode(mode: Int): Int {
            var result = mode
            while (result == 0 && !hasLine
                || result == 1 && !hasBar
                || result == 2 && !hasPie
            ) {
                result = (result + 1) % 3
            }
            return result
        }
    }

    companion object {
        fun launchReportUpdater(context: Context, widgetId: Int) {
            val inputData = Data.Builder()
                .putInt(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                .build()
            val workRequest = OneTimeWorkRequest.Builder(ReportUpdateWorker::class.java)
                .addTag(ReportUpdateWorker.JOB_UNIQUE_NAME)
                .setInputData(inputData)
                .build()
            WorkManager.getInstance(context).enqueue(workRequest)
        }
    }
}
