package ru.alexeystarchikov.moneywallet.models;

public enum TransactionFilterModeEnum {
    None,
    NotConfirmedOnly,
    ConfirmedOnly,
    ExcludeTransfers,
    Incomes,
    Expenses;

    public boolean isNone() {
        return this == TransactionFilterModeEnum.None;
    }

    public boolean isNotNone() {
        return this != TransactionFilterModeEnum.None;
    }
}
