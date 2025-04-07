package ru.alexeystarchikov.moneywallet.reports

import kotlin.uuid.Uuid

interface ReportPreferences {
    fun contains(name: String): Boolean
    fun getInt(name: String, default: Int): Int
    fun getString(name: String, default: String): String
    fun getUuid(name: String): Uuid
    fun getBoolean(name: String, default: Boolean): Boolean

    val all: Map<String, Any>

    fun edit(): ReportPreferenceEditor
    fun registerChangerListener(listener: Listener)

    interface Listener {
        fun onChange(preferences: ReportPreferenceEditor, name: String)
    }
}

fun ReportPreferences.edit(block: ReportPreferenceEditor.() -> Unit) {
    this.edit().use {
        block(it)
        it.apply()
    }
}