package ru.alexeystarchikov.moneywallet.Reports

import android.appwidget.AppWidgetManager
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import androidx.window.core.layout.WindowHeightSizeClass
import androidx.window.core.layout.WindowWidthSizeClass
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.widget.ReportWidget
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountDetailsScreen

fun NavGraphBuilder.reportsNavigation(navController: NavController) {
    composable(
        route = "reports?widgetId={widgetId}",
        deepLinks = listOf(navDeepLink { uriPattern = "mwapp://reports?widgetId={widgetId}" }),
        arguments = listOf(navArgument("widgetId") {
            type = NavType.IntType
            defaultValue = AppWidgetManager.INVALID_APPWIDGET_ID
        })
    ) { backStackEntry ->
        val viewModel = hiltViewModel<ReportsViewModel>()
        val localContext = LocalContext.current

        LaunchedEffect(Unit) {
            viewModel.initialize(localContext)
        }

        // Selecting report from widget
        val widgetId =
            backStackEntry.arguments?.getInt("widgetId") ?: AppWidgetManager.INVALID_APPWIDGET_ID
        LaunchedEffect(widgetId) {
            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val glanceId = GlanceAppWidgetManager(localContext).getGlanceIdBy(widgetId)

                var className: String?
                var config: String?
                val reports = viewModel.reports.first()
                ReportWidget().getAppWidgetState<Preferences>(localContext, glanceId).let {
                    className = it[ReportWidget.CLASS_KEY]
                    config = it[ReportWidget.CONFIG_KEY]
                }
                reports
                    .firstOrNull { p -> p.reportType.name == className && p.configName == config }
                    ?.let { p -> viewModel.selectReport(p) }
            }
        }

        val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID
            && (windowSizeClass.windowWidthSizeClass == WindowWidthSizeClass.EXPANDED || windowSizeClass.windowHeightSizeClass == WindowHeightSizeClass.EXPANDED)
        ) {
            // Tablet mode, selecting report
            LaunchedEffect(Unit) {
                viewModel.selectReport(viewModel.reports.value.first { it.configName.isNullOrEmpty() })
            }
        }

        val launchedFromWidget = widgetId != AppWidgetManager.INVALID_APPWIDGET_ID

        ReportsScreen(
            navController = navController,
            launchedFromWidget = launchedFromWidget
        )
    }
}