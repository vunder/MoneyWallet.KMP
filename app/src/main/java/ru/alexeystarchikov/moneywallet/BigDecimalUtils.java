package ru.alexeystarchikov.moneywallet;

import java.math.BigDecimal;

import androidx.annotation.Nullable;

public class BigDecimalUtils {
    public static boolean valueChanged(@Nullable BigDecimal value1, @Nullable BigDecimal value2) {
        boolean empty1 = value1 == null;
        boolean empty2 = value2 == null;
        return (empty1 && !empty2) ||
                (!empty1 && empty2) ||
                (!empty1 && /*!empty2 &&*/ value1.compareTo(value2) != 0);
    }
}
