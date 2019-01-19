package ru.alexeystarchikov.moneywallet;

import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.util.Calendar;

public class IntegerUtils {

    public static boolean valueChanged(@Nullable Integer value1, @Nullable Integer value2) {
        boolean empty1 = value1 == null;
        boolean empty2 = value2 == null;
        return (empty1 && !empty2) ||
                (!empty1 && empty2) ||
                (!empty1 && /*!empty2 &&*/ value1.compareTo(value2) != 0);
    }

}
