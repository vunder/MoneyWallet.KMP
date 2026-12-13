package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardWidget.ACCOUNTS
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardWidget.BUDGETS
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardWidget.CATEGORIES
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardWidget.CHART
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardWidget.NEXT_7_DAYS
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardWidget.RECENT_OPERATIONS
import ru.alexeystarchikov.moneywallet.util.DeviceConfiguration
import kotlin.test.Test
import kotlin.test.assertEquals

class DashboardLayoutUnitTest {
    @Test
    fun mobilePortraitIsOneColumn() = assertEquals(
        listOf(listOf(NEXT_7_DAYS, BUDGETS, CHART, CATEGORIES, ACCOUNTS, RECENT_OPERATIONS)),
        DashboardLayout.columns(DeviceConfiguration.MOBILE_PORTRAIT)
    )

    @Test
    fun mobileLandscapeAndTabletPortraitAreTwoColumns() {
        val expected = listOf(
            listOf(CHART, ACCOUNTS, BUDGETS),
            listOf(CATEGORIES, NEXT_7_DAYS, RECENT_OPERATIONS)
        )
        assertEquals(expected, DashboardLayout.columns(DeviceConfiguration.MOBILE_LANDSCAPE))
        assertEquals(expected, DashboardLayout.columns(DeviceConfiguration.TABLET_PORTRAIT))
    }

    @Test
    fun tabletLandscapeAndDesktopAreThreeColumns() {
        val expected = listOf(
            listOf(ACCOUNTS, RECENT_OPERATIONS),
            listOf(CHART, CATEGORIES),
            listOf(NEXT_7_DAYS, BUDGETS)
        )
        assertEquals(expected, DashboardLayout.columns(DeviceConfiguration.TABLET_LANDSCAPE))
        assertEquals(expected, DashboardLayout.columns(DeviceConfiguration.DESKTOP))
    }

    @Test
    fun everyLayoutShowsEveryWidgetOnce() = DeviceConfiguration.entries.forEach { config ->
        assertEquals(DashboardWidget.entries.toSet(), DashboardLayout.columns(config).flatten().toSet())
        assertEquals(DashboardWidget.entries.size, DashboardLayout.columns(config).flatten().size)
    }

    @Test
    fun budgetLimitIsThreeOnMobileAndFiveOnTabletAndDesktop() {
        assertEquals(3, DashboardLayout.budgetLimit(DeviceConfiguration.MOBILE_PORTRAIT))
        assertEquals(3, DashboardLayout.budgetLimit(DeviceConfiguration.MOBILE_LANDSCAPE))
        assertEquals(5, DashboardLayout.budgetLimit(DeviceConfiguration.TABLET_PORTRAIT))
        assertEquals(5, DashboardLayout.budgetLimit(DeviceConfiguration.TABLET_LANDSCAPE))
        assertEquals(5, DashboardLayout.budgetLimit(DeviceConfiguration.DESKTOP))
    }
}
