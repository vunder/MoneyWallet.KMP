package ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain

import ru.alexeystarchikov.moneywallet.models.Transaction

class ShortcutsInfo(
    var id: String,
    var shortText: String,
    var longText: String?,
    var transaction: Transaction = Transaction(),
    var tags: List<String>? = null
)
