package ru.alexeystarchikov.moneywallet.Services.Notifications.Models;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Models.Transaction;

public class TransactionNotification {

    public Transaction Transaction;
    public Transaction OtherTransaction;
    public List<Split> Splits;

}
