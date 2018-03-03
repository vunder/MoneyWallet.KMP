package ru.alexeystarchikov.moneywallet.Services.Notifications.Models;

import java.math.BigDecimal;

import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Project;

public class SplitNotificationModel {

    public int Id;
    public BigDecimal Amount;
    public Project Project = null;
    public Category Category = null;
    public String Memo;

}
