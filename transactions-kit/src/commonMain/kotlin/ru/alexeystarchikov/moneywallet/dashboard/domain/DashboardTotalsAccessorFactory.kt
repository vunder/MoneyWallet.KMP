package ru.alexeystarchikov.moneywallet.dashboard.domain

import androidx.datastore.preferences.core.MutablePreferences

interface DashboardTotalsAccessorFactory {
    fun create(preferences: MutablePreferences): DashboardTotalsAccessor
}
