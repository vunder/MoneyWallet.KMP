package ru.alexeystarchikov.moneywallet.models

enum class Theme(val value: Int) {
    System(0), Light(1), Dark(2);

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