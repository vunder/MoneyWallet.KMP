package ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain

import ru.alexeystarchikov.moneywallet.preferences.ShortcutsInfo

interface ShortcutsProvider {
    fun getShortcuts(): List<ShortcutsInfo>
}
