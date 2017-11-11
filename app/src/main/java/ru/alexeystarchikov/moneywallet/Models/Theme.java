package ru.alexeystarchikov.moneywallet.Models;

import org.jetbrains.annotations.NotNull;

/**
 * Created by alexe on 11.11.2017.
 */

public enum Theme {

    Default(0),
    Light(1),
    Dark(2);

    private int mValue;

    Theme(int value) {
        mValue = value;
    }

    public static Theme fromString(@NotNull String value) {
        switch (value) {
            case "Dark":
                return Theme.Dark;
            case "Light":
                return Theme.Light;
        }
        return Theme.Default;
    }

}
