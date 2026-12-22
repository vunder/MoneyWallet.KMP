package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.io.files.Path

/** File name for save dialogs, which append the extension themselves. */
val Path.nameWithoutExtension: String
    get() = name.substringBeforeLast('.')
