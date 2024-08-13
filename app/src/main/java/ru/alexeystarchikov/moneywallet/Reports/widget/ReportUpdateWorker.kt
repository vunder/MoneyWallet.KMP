package ru.alexeystarchikov.moneywallet.Reports.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.application.ReportConfigLoaderImpl
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportClassType
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.Reports.domain.toReportType
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.widget.renders.BarChartRenderInterface
import ru.alexeystarchikov.moneywallet.Reports.widget.renders.LineChartRenderInterface
import ru.alexeystarchikov.moneywallet.Reports.widget.renders.PieChartRenderInterface
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.logError
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.lang.reflect.InvocationTargetException

@HiltWorker
class ReportUpdateWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val mDatabase: MoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor,
) : CoroutineWorker(context, workerParams) {
    override suspend fun doWork(): Result {
        val inputData = inputData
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
        val chartItems: List<ChartItem>?
        val clazz: Class<out CustomReportViewModel> = try {
            ReportClassType.valueOf(typeName).toClass()
//            Class.forName(className).asSubclass(CustomReportViewModel::class.java)
        } catch (e: ClassNotFoundException) {
            return Result.failure()
        }
        try {
            val ctor = clazz.getConstructor(
                MoneyWalletDatabase::class.java,
                TransactionPreferenceAccessor::class.java,
                ReportConfigLoader::class.java
            )
            val vm = ctor.newInstance(mDatabase, preferenceAccessor, ReportConfigLoaderImpl(applicationContext))
            vm.load(clazz.toReportType(), config)
            vm.reportTitle.first()
            vm.updateInternal(mDatabase.currencyRepo.mainCurrency.first())
            chartItems = vm.chartItems().first()
        } catch (e: IllegalAccessException) {
            return Result.failure()
        } catch (e: InstantiationException) {
            return Result.failure()
        } catch (e: InvocationTargetException) {
            return Result.failure()
        } catch (e: NoSuchMethodException) {
            return Result.failure()
        }
        if (chartItems.isEmpty()) return Result.failure()
        val renderClassName =
            clazz.name.replace(".ViewModels.", ".widget.renders.").replace("ViewModel", "Render")
        val renderClazz: Class<*>? = try {
            Class.forName(renderClassName)
        } catch (e: ClassNotFoundException) {
            null
        }
        if (renderClazz == null) return Result.failure()
        var bitmap: Bitmap? = null
        try {
            val imageWidth = inputData.getInt("width", 100) * 2
            val imageHeight = inputData.getInt("height", 100) * 2
            bitmap = Bitmap.createBitmap(imageWidth, imageHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Background fill color
            val fill = Paint()
            fill.style = Paint.Style.FILL
            fill.color = Color.TRANSPARENT
            canvas.drawRect(0f, 0f, imageWidth.toFloat(), imageHeight.toFloat(), fill)

            val render = try {
                renderClazz.getConstructor().newInstance()
            } catch (e: IllegalAccessException) {
                return Result.failure()
            } catch (e: InstantiationException) {
                return Result.failure()
            } catch (e: InvocationTargetException) {
                return Result.failure()
            } catch (e: NoSuchMethodException) {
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
                } catch (e: IOException) {
                    return Result.failure()
                }
            }
            val stream: FileOutputStream
            try {
                stream = FileOutputStream(file)
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            } catch (e: FileNotFoundException) {
                logError(e, "ReportUpdateWorker.saveImageToFile")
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

    init {
        AppLanguageHelper.changeLanguage(context)
    }
}
