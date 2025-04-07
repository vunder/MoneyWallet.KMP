package ru.alexeystarchikov.moneywallet.reports

import kotlin.uuid.Uuid

interface ReportPreferenceEditor : AutoCloseable {
    fun putBoolean(name: String, value: Boolean): ReportPreferenceEditor
    fun putInt(name: String, value: Int): ReportPreferenceEditor
    fun putUuid(name: String, value: Uuid): ReportPreferenceEditor
    fun putString(name: String, value: String): ReportPreferenceEditor
    fun remove(name: String): ReportPreferenceEditor
    fun apply()
}