package ru.alexeystarchikov.moneywallet.models

enum class AccountType(val value: Int) {
    Cash(0),
    BankAccount(1),
    DebitCard(2),
    CreditCard(3),
    Credit(4),
    Investments(5),
    Loan(6),
    Deposit(7),
    Other(0xFF);

    val int: Int
        get() = if (this == Other) 0xFF else ordinal

    companion object {
        fun fromInt(value: Int): AccountType {
            return if (value == 0xFF || value == 8) Other else values()[value]
        }
    }
}
