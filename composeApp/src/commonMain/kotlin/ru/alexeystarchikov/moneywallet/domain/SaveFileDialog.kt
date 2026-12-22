package ru.alexeystarchikov.moneywallet.domain

import kotlinx.io.files.Path

fun interface SaveFileDialog {
    /**
     * Asks the user where to save a copy of [source] and writes it there.
     * Returns false if the user cancelled the dialog.
     */
    suspend fun saveCopy(source: Path): Boolean
}
