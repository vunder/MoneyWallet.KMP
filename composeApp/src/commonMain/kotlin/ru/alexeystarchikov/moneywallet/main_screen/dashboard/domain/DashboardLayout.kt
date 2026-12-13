package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardWidget.ACCOUNTS
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardWidget.BUDGETS
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardWidget.CATEGORIES
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardWidget.CHART
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardWidget.NEXT_7_DAYS
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardWidget.RECENT_OPERATIONS
import ru.alexeystarchikov.moneywallet.util.DeviceConfiguration

/** Independent Dashboard widgets below the KPI header. */
enum class DashboardWidget { NEXT_7_DAYS, BUDGETS, CHART, CATEGORIES, ACCOUNTS, RECENT_OPERATIONS }

/** Decides where each widget goes for a window class (see #76 "Layout"). */
object DashboardLayout {
    private val ONE = listOf(listOf(NEXT_7_DAYS, BUDGETS, CHART, CATEGORIES, ACCOUNTS, RECENT_OPERATIONS))
    private val TWO = listOf(
        listOf(CHART, ACCOUNTS, BUDGETS),
        listOf(CATEGORIES, NEXT_7_DAYS, RECENT_OPERATIONS)
    )
    private val THREE = listOf(
        listOf(ACCOUNTS, RECENT_OPERATIONS),
        listOf(CHART, CATEGORIES),
        listOf(NEXT_7_DAYS, BUDGETS)
    )

    /** Budgets widget (#87): at most 3 budgets on mobile, 5 on tablet / desktop. */
    fun budgetLimit(configuration: DeviceConfiguration): Int = when (configuration) {
        DeviceConfiguration.MOBILE_PORTRAIT, DeviceConfiguration.MOBILE_LANDSCAPE -> 3
        DeviceConfiguration.TABLET_PORTRAIT, DeviceConfiguration.TABLET_LANDSCAPE, DeviceConfiguration.DESKTOP -> 5
    }

    fun columns(configuration: DeviceConfiguration): List<List<DashboardWidget>> = when (configuration) {
        DeviceConfiguration.MOBILE_PORTRAIT -> ONE
        DeviceConfiguration.MOBILE_LANDSCAPE, DeviceConfiguration.TABLET_PORTRAIT -> TWO
        DeviceConfiguration.TABLET_LANDSCAPE, DeviceConfiguration.DESKTOP -> THREE
    }
}
