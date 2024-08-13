package ru.alexeystarchikov.moneywallet.Reports.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Log
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.components.CircleIconButton
import androidx.glance.appwidget.components.Scaffold
import androidx.glance.appwidget.components.TitleBar
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.AccountBalanceReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.DailyExpensesReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.DynamicsInCategoriesReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ExpenseCategoriesReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.IncomeCategoriesReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.NetWorthReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ProfitAndLossReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ProjectsReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReceiversReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.TagsReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportClassType
import java.io.File

class ReportWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val file = File(context.filesDir, "$widgetId.png")

        var bitmap: Bitmap? = null

        provideContent {
            if (file.exists()) {
                bitmap = BitmapFactory.decodeFile(file.path)
            }

            val name = currentState(key = NAME_KEY) ?: ""
            var typeName = currentState(key = TYPE_KEY) ?: ""
            if (typeName.isBlank()) {
                val className = currentState(key = CLASS_KEY) ?: ""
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
            val configName = currentState(key = CONFIG_KEY) ?: ""
            Log.d("", "provideContent $id $name")

            GlanceTheme {
                Log.d("", "GlanceTheme $id")
                Scaffold(
                    modifier = GlanceModifier.fillMaxSize(),
                    horizontalPadding = 4.dp,
                    titleBar = {
                        TitleBar(
                            startIcon = ImageProvider(R.drawable.ic_show_chart_black_24dp),
                            title = name
                        )
                    }
                ) {
                    Box(
                        modifier = GlanceModifier.fillMaxSize(),
                        contentAlignment = Alignment.TopEnd
                    ) {
                        if (bitmap != null)
                            Image(
                                modifier = GlanceModifier
                                    .fillMaxSize()
                                    .padding(bottom = 12.dp)
                                    .clickable(
                                        actionRunCallback<OpenReportAction>(
                                            actionParametersOf(
                                                OpenReportAction.TYPE to typeName,
                                                OpenReportAction.CONFIG to configName,
                                            )
                                        )
                                    ),
                                provider = ImageProvider(bitmap!!),
                                contentDescription = null
                            )

                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                            CircleIconButton(
                                imageProvider = ImageProvider(R.drawable.ic_settings_black_24dp),
                                contentDescription = null,
                                backgroundColor = GlanceTheme.colors.widgetBackground,
                                onClick = actionStartActivity<ReportWidgetConfigureActivity>(
                                    actionParametersOf(
                                        ActionParameters.Key<Int>(AppWidgetManager.EXTRA_APPWIDGET_ID) to widgetId,
                                    )
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        super.onDelete(context, glanceId)

        val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        val file = File(context.filesDir, "$widgetId.png")
        if (file.exists())
            file.delete()
    }

    companion object {
        val CONFIG_KEY = stringPreferencesKey("CONFIG_KEY")
        val CLASS_KEY = stringPreferencesKey("CLASS_KEY")
        val TYPE_KEY = stringPreferencesKey("TYPE_KEY")
        val NAME_KEY = stringPreferencesKey("NAME_KEY")
        val VIEW_TYPE_KEY = intPreferencesKey("VIEW_TYPE_KEY")
    }
}
