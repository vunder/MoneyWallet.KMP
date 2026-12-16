package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

/** Dashboard period: the calendar day, week, month or year containing today. See GLOSSARY.md. */
enum class DashboardPeriod {
    DAY, WEEK, MONTH, YEAR;

    val hasSavingsRate: Boolean get() = this == MONTH || this == YEAR

    companion object {
        val Default = MONTH

        fun fromName(name: String?): DashboardPeriod =
            entries.firstOrNull { it.name == name } ?: Default
    }
}
