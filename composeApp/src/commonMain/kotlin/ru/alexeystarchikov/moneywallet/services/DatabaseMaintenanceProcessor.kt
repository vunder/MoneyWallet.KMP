package ru.alexeystarchikov.moneywallet.services

import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.DatabaseMaintenanceNotifier
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage

class DatabaseMaintenanceProcessor(
    private val database: IMoneyWalletDatabase,
    private val dashboardStorage: DashboardTotalsStorage,
    private val widgetHelper: WidgetHelper,
    private val notifier: DatabaseMaintenanceNotifier,
) {
    suspend fun process() {

    }
}
