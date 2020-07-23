package ru.alexeystarchikov.moneywallet.Preferences;

import java.util.List;

import ru.alexeystarchikov.moneywallet.models.Transaction;

public class ShortcutsInfo {
    public String id;
    String shortText;
    String longText;
    public Transaction transaction;
    public List<String> tags;

    ShortcutsInfo(String id, String shortText, String longText) {
        this.id = id;
        this.shortText = shortText;
        this.longText = longText;
    }
}
