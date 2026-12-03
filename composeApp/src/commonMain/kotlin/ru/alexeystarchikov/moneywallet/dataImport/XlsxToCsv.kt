package ru.alexeystarchikov.moneywallet.dataImport

import kotlinx.io.Source

/** Converts the first sheet of an .xlsx into CSV records the CSV import pipeline reads. Consumes [source]. */
expect fun xlsxToCsv(source: Source): Source
