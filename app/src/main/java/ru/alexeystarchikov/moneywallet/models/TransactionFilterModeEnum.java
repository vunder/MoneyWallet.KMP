package ru.alexeystarchikov.moneywallet.models;

public enum TransactionFilterModeEnum {
    None,
    NotConfirmedOnly,
    ConfirmedOnly,
    ExcludeTransfers,
    Incomes,
    Expenses
}
