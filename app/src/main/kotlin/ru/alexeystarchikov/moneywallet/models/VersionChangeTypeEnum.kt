package ru.alexeystarchikov.moneywallet.models

enum class VersionChangeTypeEnum {
    Additional, Removal, Fix;

    fun toText(): String? {
        return when (this) {
            Additional -> "+"
            Removal -> "-"
            Fix -> "*"
        }
        return null
    }
}