package ru.alexeystarchikov.moneywallet.models;

/**
 * Created by alexe on 03.09.2017.
 */

public enum ScheduleEditHistory {

    Create,
    Edit,
    Delete,
    Skip,
    Postpone,
    Execute,
    EditAndExecute,
    NothingToExecute,
    ExecuteAutomatically,
    NothingToExecuteAutomatically

}
