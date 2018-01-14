package ru.alexeystarchikov.moneywallet.Models;

/**
 * Created by alexe on 26.08.2017.
 */

public enum AccountType {
    Cash(0),
    BankAccount(1),
    DebitCard(2),
    CreditCard(3),
    Credit(4),
    Investments(5),
    Loan(6),
    Other(0xFF);

    private int mValue;

    AccountType(int value) {
        mValue = value;
    }

    public int getInt() {
        if (this == AccountType.Other)
            return 0xFF;
        return this.ordinal();
    }

    public static AccountType fromInt(int value) {
        if (value == 0xFF || value == 7)
            return AccountType.Other;
        return AccountType.values()[value];
    }

}
