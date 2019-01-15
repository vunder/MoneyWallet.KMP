package ru.alexeystarchikov.moneywallet;

import androidx.annotation.Nullable;

public class StringUtils {
    /**
     * Returns true if the string is null or 0-length.
     * @param str the string to be examined
     * @return true if str is null or zero length
     */
    public static boolean isEmpty(@Nullable CharSequence str) {
        return str == null || str.length() == 0;
    }

    public static boolean textChanged(@Nullable CharSequence str1, @Nullable CharSequence str2) {
        boolean empty1 = isEmpty(str1);
        boolean empty2 = isEmpty(str2);
        return (empty1 && !empty2) ||
                (!empty1 && empty2) ||
                (!empty1 && /*!empty2 &&*/ !str1.equals(str2));
    }
}
