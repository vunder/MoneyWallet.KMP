package ru.alexeystarchikov.moneywallet.Models;

/**
 * Created by alexe on 27.08.2017.
 */

public enum VersionChangeTypeEnum {

    Additional,
    Removal,
    Fix;

    public String ToText() {
        switch (this) {
            case Additional:
                return "+";
            case Removal:
                return "-";
            case Fix:
                return "*";
        }
        return null;
    }
}
