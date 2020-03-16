package ru.alexeystarchikov.moneywallet.Models;

public enum TransactionFilterModeEnum {
    None,
    NotConfirmedOnly,
    ConfirmedOnly,
    ExcludeTransfers,
    Incomes,
    Expenses
}
