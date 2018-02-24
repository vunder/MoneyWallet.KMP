package ru.alexeystarchikov.moneywallet.Services.Notifications.Models;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Models.TransactionImage;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;

public class TransactionNotification {

    public Transaction Transaction;
    public TransactionLocation Location;
    public Transaction OtherTransaction;
    public TransactionLocation OtherLocation;
    public List<Split> Splits;
    public List<TransactionImage> Images;
    public boolean FromSync;

}
