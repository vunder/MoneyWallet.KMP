package ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain

import ru.alexeystarchikov.moneywallet.preferences.ShortcutsInfo

interface ShortcutsProvider {
    fun getShortcuts(): List<ShortcutsInfo>

    fun getById(id: String): ShortcutsInfo?

    fun canAddMoreShortcuts(): Boolean

    /**
     * Pin a shortcut to a desktop
     */
    fun pin(shortcutInfo: ShortcutsInfo)

    /**
     * Remove shortcut with @param id
     */
    fun remove(id: String)
}
