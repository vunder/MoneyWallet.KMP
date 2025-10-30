package ru.alexeystarchikov.moneywallet.models

enum class Theme(val value: Int) {
    System(0), Light(1), Dark(2);

    fun toBool(): Boolean? =
        when (this) {
            System -> null
            Light -> false
            Dark -> true
        }

    companion object {
        fun fromString(value: String): Theme {
            when (value) {
                "Dark" -> return Dark
                "Light" -> return Light
            }
            return System
        }
    }
}