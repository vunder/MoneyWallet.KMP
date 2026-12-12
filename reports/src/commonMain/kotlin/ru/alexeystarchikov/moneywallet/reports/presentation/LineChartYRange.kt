package ru.alexeystarchikov.moneywallet.reports.presentation

/** Y-axis range for a line chart: always includes 0, padded by 5% of the span away from zero. */
internal fun lineChartYRange(values: List<Float>): ClosedFloatingPointRange<Float> {
    val low = minOf(0f, values.minOrNull() ?: 0f)
    val high = maxOf(0f, values.maxOrNull() ?: 0f)
    if (low == high) return low..(low + 1f)
    val padding = (high - low) * 0.05f
    return (if (low < 0f) low - padding else low)..(if (high > 0f) high + padding else high)
}
