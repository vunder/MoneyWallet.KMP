package ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain

import ru.alexeystarchikov.moneywallet.models.Transaction

interface ShortcutsProvider {
    fun shortcutsSupported(): Boolean
    fun pinningSupported(): Boolean

    fun getShortcuts(): List<ShortcutsInfo>

    fun getById(id: String): ShortcutsInfo?

    fun canAddMoreShortcuts(): Boolean

    /**
     * Pin a shortcut to a desktop
     */
    fun pin(id: String)

    /**
     * Adds a new dynamic shortcut
     * @return An identifier of the created shortcut
     */
    fun add(
        shortText: String,
        longText: String?,
        transaction: Transaction,
        tags: List<String?>?
    ): String

    /**
     * Update existing dynamic shortcut
     */
    fun update(
        id: String,
        shortText: String,
        longText: String?,
        transaction: Transaction,
        tags: List<String?>?
    )

    /**
     * Remove shortcut with @param id
     */
    fun remove(id: String)

    fun installQrCodeScanShortcut()
    fun removeQrCodeScanShortcut()
}
