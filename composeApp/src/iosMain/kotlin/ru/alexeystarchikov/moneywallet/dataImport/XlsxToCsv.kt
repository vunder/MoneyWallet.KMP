package ru.alexeystarchikov.moneywallet.dataImport

import kotlinx.io.Source

actual val isXlsxImportSupported = false

actual fun xlsxToCsv(source: Source): Source = throw UnsupportedOperationException("xlsx import on iOS: #49")
