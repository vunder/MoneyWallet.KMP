package ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring

/**
 * Map week day names to dictionary:
 *   ("ISO number" - 1) to "Day name"
 */
fun List<String>.weekDaysToIsoNumber(firstDayOfWeek: Int): Map<Int, String> {
    // weekDays are always from Monday to Sunday
    // Required mapping ISO day of week (Sun - Sat) to week day names
    // Reorder week days according to the first day of week
    val orderedWeekDays =
        this.filterIndexed { index, _ -> (index + 1) in (firstDayOfWeek..7) } + this.filterIndexed { index, _ -> (index + 1) in (1 until firstDayOfWeek) }
    val weekDaysToIsoNumber = mapOf(
        this[0] to 1,
        this[1] to 2,
        this[2] to 3,
        this[3] to 4,
        this[4] to 5,
        this[5] to 6,
        this[6] to 0
    )
    return orderedWeekDays.associateBy { weekDaysToIsoNumber[it]!! }
}