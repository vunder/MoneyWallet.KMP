package ru.alexeystarchikov.moneywallet.dataImport

import kotlinx.io.Source

/** False where [xlsxToCsv] is not implemented yet (iOS, see #49); the picker then offers only CSV. */
expect val isXlsxImportSupported: Boolean

/** Converts the first sheet of an .xlsx into CSV records the CSV import pipeline reads. Consumes [source]. */
expect fun xlsxToCsv(source: Source): Source
