package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import androidx.datastore.preferences.core.MutablePreferences

interface DashboardTotalsAccessorFactory {
    fun create(preferences: MutablePreferences): DashboardTotalsAccessor
}
