package ru.alexeystarchikov.moneywallet.Services.Notifications.Models;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.TransactionImage;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;

public class TransactionNotificationModel {

    public int Id;
    public Receiver Receiver;
    public Date Date;
    public Account Account;
    public BigDecimal Amount;
    public Category Category = null;
    public Project Project = null;
    public boolean Confirmed;
    public String Number;
    public String Memo;
    public String Contact;

    public TransactionLocation Location;
    public List<SplitNotificationModel> Splits;
    public List<TransactionImage> Images;

}
