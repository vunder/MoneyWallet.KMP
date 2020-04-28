package ru.alexeystarchikov.moneywallet.Preferences;

import ru.alexeystarchikov.moneywallet.Models.Transaction;

public class ShortcutsInfo {
    public String id;
    String shortText;
    String longText;
    public Transaction transaction;

    ShortcutsInfo(String id, String shortText, String longText) {
        this.id = id;
        this.shortText = shortText;
        this.longText = longText;
    }
}
