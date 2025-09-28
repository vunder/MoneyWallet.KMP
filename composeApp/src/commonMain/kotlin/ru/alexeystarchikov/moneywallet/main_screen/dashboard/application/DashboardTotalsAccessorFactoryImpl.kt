package ru.alexeystarchikov.moneywallet.main_screen.dashboard.application

import androidx.datastore.preferences.core.MutablePreferences
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsAccessor
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsAccessorFactory

class DashboardTotalsAccessorFactoryImpl : DashboardTotalsAccessorFactory {
    override fun create(preferences: MutablePreferences): DashboardTotalsAccessor =
        DashboardTotalsAccessorImpl(preferences)
}
