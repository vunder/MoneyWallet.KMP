package ru.alexeystarchikov.moneywallet.Preferences;

import ru.alexeystarchikov.moneywallet.Models.Transaction;

public class LinkInfo {
    public String id;
    public String shortText;
    public String longText;
    public Transaction transaction;

    LinkInfo(String id, String shortText, String longText) {
        this.id = id;
        this.shortText = shortText;
        this.longText = longText;
    }
}
