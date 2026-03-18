package ru.alexeystarchikov.moneywallet.models

enum class ScheduleEditHistory {
    Create,
    Edit,
    Delete,
    Skip,
    Postpone,
    Execute,
    EditAndExecute,
    NothingToExecute,
    ExecuteAutomatically,
    NothingToExecuteAutomatically;

    fun requireHistory(): Boolean =
        this == Edit || this == Execute || this == EditAndExecute || this == ExecuteAutomatically
}
