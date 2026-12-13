package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

/** Dashboard expense chart view (#83): Pace (current vs previous period) or rolling Window. */
enum class DashboardChartMode {
    PACE, WINDOW;

    companion object {
        fun fromName(name: String?): DashboardChartMode = entries.firstOrNull { it.name == name } ?: PACE
    }
}
