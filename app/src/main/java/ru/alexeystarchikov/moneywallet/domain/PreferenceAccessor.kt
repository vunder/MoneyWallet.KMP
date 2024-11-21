package ru.alexeystarchikov.moneywallet.domain

interface PreferenceAccessor {
    val isRussian: Boolean

    var exportDateFormat: String
    var exportDecimalSeparator: String
    var exportGroupSeparator: String
    var exportFieldsOrder: String?
}
