package ru.alexeystarchikov.moneywallet.Reports.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.widget.renders.BarChartRenderInterface
import ru.alexeystarchikov.moneywallet.Reports.widget.renders.LineChartRenderInterface
import ru.alexeystarchikov.moneywallet.Reports.widget.renders.PieChartRenderInterface
import ru.alexeystarchikov.moneywallet.Reports.widget.ReportWidgetConfigureActivity.Companion.loadBackgroundColor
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
    private val mDatabase: MoneyWalletDatabase
) : CoroutineWorker(context, workerParams) {
    override suspend fun doWork(): Result {
        val inputData = inputData
        val widgetId = inputData.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, 0)
        val name = inputData.getString("name")!!
        val className = inputData.getString("class")
        val config = inputData.getString("config")
        val mode = inputData.getInt("mode", -1)
        if (className.isNullOrBlank() || mode < 0) return Result.failure()
        val chartItems: List<ChartItem>?
        val clazz: Class<out CustomReportViewModel> = try {
            Class.forName(className).asSubclass(CustomReportViewModel::class.java)
        } catch (e: ClassNotFoundException) {
            return Result.failure()
        }
        val database = MoneyWalletDatabase.createInstance(applicationContext)
        try {
            val ctor = clazz.getConstructor(MoneyWalletDatabase::class.java)
            val vm = ctor.newInstance(database)
            val reportPresenter = ReportPresenter(clazz, name, "", config)
            vm.setPresenter(reportPresenter, applicationContext)
            vm.updateInternal(mDatabase.currencyDao.mainCurrency().first())
            chartItems = vm.getItems()
        } catch (e: IllegalAccessException) {
            return Result.failure()
        } catch (e: InstantiationException) {
            return Result.failure()
        } catch (e: InvocationTargetException) {
            return Result.failure()
        } catch (e: NoSuchMethodException) {
            return Result.failure()
        } finally {
            database.close()
        }
        if (chartItems.isNullOrEmpty()) return Result.failure()
        val renderClassName =
            className.replace(".ViewModels.", ".widget.renders.").replace("ViewModel", "Render")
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
            val backgroundColor = loadBackgroundColor(applicationContext, widgetId)
            if (backgroundColor != 0) {
                val fill = Paint()
                fill.style = Paint.Style.FILL
                fill.color = backgroundColor
                canvas.drawRect(0f, 0f, imageWidth.toFloat(), imageHeight.toFloat(), fill)
            }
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
        val intent = Intent(applicationContext, ReportWidget::class.java)
        intent.action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        applicationContext.sendBroadcast(intent)
        return Result.success()
    }

    companion object {
        const val JOB_UNIQUE_NAME = "reportUpdate"
    }

    init {
        AppLanguageHelper.changeLanguage(context)
    }
}
