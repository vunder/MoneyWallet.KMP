package ru.alexeystarchikov.moneywallet.dataImport

import kotlinx.io.Source
import kotlinx.io.readByteArray

actual fun xlsxToCsv(source: Source): Source =
    readZipEntries(source.readByteArray()).let { entries -> xlsxPartsToCsv { entries[it]?.decodeToString() } }
