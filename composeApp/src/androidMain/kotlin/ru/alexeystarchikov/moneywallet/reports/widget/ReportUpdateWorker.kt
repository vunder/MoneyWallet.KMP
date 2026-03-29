package ru.alexeystarchikov.moneywallet.reports.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Log
import androidx.core.graphics.createBitmap
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.lifecycle.SavedStateHandle
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper
import ru.alexeystarchikov.moneywallet.reports.application.ReportDetailsViewModel
import ru.alexeystarchikov.moneywallet.reports.domain.ReportCalculatorFactory
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.reports.widget.renders.BarChartRenderInterface
import ru.alexeystarchikov.moneywallet.reports.widget.renders.LineChartRenderInterface
import ru.alexeystarchikov.moneywallet.reports.widget.renders.PieChartRenderInterface
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.lang.reflect.InvocationTargetException

class ReportUpdateWorker(
    context: Context,
    workerParams: WorkerParameters,
    private val database: IMoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val reportConfigLoader: ReportConfigLoader,
    private val reportEnumerator: ReportEnumerator,
    private val reportCalculatorFactory: ReportCalculatorFactory,
    private val platform: Platform,
    private val crashLogger: CrashLogger
) : CoroutineWorker(context, workerParams) {
    override suspend fun doWork(): Result {
        val language = appPreferenceAccessor.languageFlow.first()
        AppLanguageHelper.changeLanguage(
            context = applicationContext,
            lang = language,
            onLanguageChange = { runBlocking { appPreferenceAccessor.setLanguage(it) } },
            crashLogger = crashLogger
        )

        val widgetId = inputData.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, 0)
        Log.d("", "ReportUpdateWorker.doWork with widgetId=$widgetId")
        val manager = GlanceAppWidgetManager(applicationContext)
        val glanceId = manager.getGlanceIdBy(widgetId)

        var typeName: String
        var className = ""
        var config: String
        var mode: Int

        ReportWidget().getAppWidgetState<Preferences>(applicationContext, glanceId).let {
            typeName = it[ReportWidget.TYPE_KEY] ?: ""
            config = it[ReportWidget.CONFIG_KEY] ?: ""
            mode = it[ReportWidget.VIEW_TYPE_KEY] ?: -1
            if (typeName.isBlank()) {
                className = it[ReportWidget.CLASS_KEY] ?: ""
                typeName = when (className) {
                    "ru.alexeystarchikov.moneywallet.Reports.ViewModels.NetWorthReportViewModel" -> ReportClassType.NetWorth.name
                    "ru.alexeystarchikov.moneywallet.Reports.ViewModels.AccountBalanceReportViewModel" -> ReportClassType.AccountBalance.name
                    "ru.alexeystarchikov.moneywallet.Reports.ViewModels.ProfitAndLossReportViewModel" -> ReportClassType.ProfitAndLoss.name
                    "ru.alexeystarchikov.moneywallet.Reports.ViewModels.ProjectsReportViewModel" -> ReportClassType.Projects.name
                    "ru.alexeystarchikov.moneywallet.Reports.ViewModels.IncomeCategoriesReportViewModel" -> ReportClassType.IncomeCategory.name
                    "ru.alexeystarchikov.moneywallet.Reports.ViewModels.ExpenseCategoriesReportViewModel" -> ReportClassType.ExpenseCategory.name
                    "ru.alexeystarchikov.moneywallet.Reports.ViewModels.DynamicsInCategoriesReportViewModel" -> ReportClassType.DynamicsInCategories.name
                    "ru.alexeystarchikov.moneywallet.Reports.ViewModels.DailyExpensesReportViewModel" -> ReportClassType.DailyExpenses.name
                    "ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReceiversReportViewModel" -> ReportClassType.Receivers.name
                    "ru.alexeystarchikov.moneywallet.Reports.ViewModels.TagsReportViewModel" -> ReportClassType.Tags.name
                    else -> ""
                }
            }
        }
        if (className.isNotBlank()) {
            updateAppWidgetState(applicationContext, glanceId) {
                it.remove(ReportWidget.CLASS_KEY)
                it[ReportWidget.TYPE_KEY] = typeName
            }
        }

        if (typeName.isBlank() || mode < 0) return Result.failure()

        val reportDetailsViewModel = ReportDetailsViewModel(
            SavedStateHandle(
                mapOf(
                    "reportType" to ReportClassType.valueOf(typeName).name,
                    "configName" to config
                )
            ),
            reportConfigLoader,
            reportEnumerator,
            reportCalculatorFactory,
            database,
            preferenceAccessor,
            platform
        )

        val chartItems = withTimeoutOrNull(2000) { reportDetailsViewModel.items.drop(1).first() }

        if (chartItems == null || chartItems.isEmpty()) return Result.failure()
        val renderClassName =
            "ru.alexeystarchikov.moneywallet.reports.widget.renders.${typeName}ReportRender"
        val renderClazz: Class<*>? = try {
            Class.forName(renderClassName)
        } catch (_: ClassNotFoundException) {
            null
        }
        if (renderClazz == null) return Result.failure()
        var bitmap: Bitmap? = null
        try {
            val imageWidth = inputData.getInt("width", 100) * 2
            val imageHeight = inputData.getInt("height", 100) * 2
            bitmap = createBitmap(imageWidth, imageHeight)
            val canvas = Canvas(bitmap)

            // Background fill color
            val fill = Paint()
            fill.style = Paint.Style.FILL
            fill.color = Color.TRANSPARENT
            canvas.drawRect(0f, 0f, imageWidth.toFloat(), imageHeight.toFloat(), fill)

            val render = try {
                renderClazz.getConstructor().newInstance()
            } catch (_: IllegalAccessException) {
                return Result.failure()
            } catch (_: InstantiationException) {
                return Result.failure()
            } catch (_: InvocationTargetException) {
                return Result.failure()
            } catch (_: NoSuchMethodException) {
                return Result.failure()
            }
            when (mode) {
                0 -> (render as LineChartRenderInterface).renderLineChart(chartItems, canvas)
                1 -> (render as BarChartRenderInterface).renderBarChart(chartItems, canvas)
                2 -> (render as PieChartRenderInterface).renderPieChart(chartItems, canvas)
            }
            val file = File(applicationContext.filesDir, "$widgetId.png")
            if (!file.exists()) {
                try {
                    if (!file.createNewFile()) return Result.failure()
                } catch (_: IOException) {
                    return Result.failure()
                }
            }
            val stream: FileOutputStream
            try {
                stream = FileOutputStream(file)
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            } catch (e: FileNotFoundException) {
                crashLogger.logError(e, "ReportUpdateWorker.saveImageToFile")
                return Result.failure()
            }
        } finally {
            bitmap?.recycle()
        }

        ReportWidget().update(applicationContext, glanceId)

        return Result.success()
    }

    companion object {
        const val JOB_UNIQUE_NAME = "reportUpdate"
    }
}
