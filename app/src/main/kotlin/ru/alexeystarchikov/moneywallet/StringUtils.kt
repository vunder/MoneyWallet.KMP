package ru.alexeystarchikov.moneywallet

object StringUtils {
    /**
     * Returns true if the string is null or 0-length.
     * @param str the string to be examined
     * @return true if str is null or zero length
     */
    @JvmStatic
    fun isEmpty(str: CharSequence?): Boolean {
        return str == null || str.isEmpty()
    }

    @JvmStatic
    fun textChanged(str1: CharSequence?, str2: CharSequence?): Boolean {
        val empty1 = isEmpty(str1)
        val empty2 = isEmpty(str2)
        return empty1 && !empty2 ||
                !empty1 && empty2 ||
                !empty1 &&  /*!empty2 &&*/str1 != str2
    }
}