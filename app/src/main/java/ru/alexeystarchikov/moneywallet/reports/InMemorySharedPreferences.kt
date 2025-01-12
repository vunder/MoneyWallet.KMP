package ru.alexeystarchikov.moneywallet.reports

import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import androidx.datastore.preferences.core.Preferences
import java.util.*

class InMemorySharedPreferences private constructor() : SharedPreferences {
    private val map: MutableMap<String, Any?> = HashMap()
    private val listeners = HashSet<OnSharedPreferenceChangeListener>()

    private fun copyFrom(source: Preferences) {
        map.putAll(source.asMap().map { it.key.name to it.value })
    }

    override fun getAll(): Map<String, *> {
        return HashMap(map)
    }

    override fun getString(key: String, defValue: String?): String? {
        val value = map[key]
        return if (value != null) value as String? else defValue
    }

    override fun getStringSet(key: String, defValues: Set<String>?): Set<String>? {
        val value = map[key]
        @Suppress("UNCHECKED_CAST")
        return if (value != null) value as Set<String>? else defValues
    }

    override fun getInt(key: String, defValue: Int): Int {
        val value = map[key]
        return if (value != null) value as Int else defValue
    }

    override fun getLong(key: String, defValue: Long): Long {
        val value = map[key]
        return if (value != null) value as Long else defValue
    }

    override fun getFloat(key: String, defValue: Float): Float {
        val value = map[key]
        return if (value != null) value as Float else defValue
    }

    override fun getBoolean(key: String, defValue: Boolean): Boolean {
        val value = map[key]
        return if (value != null) value as Boolean else defValue
    }

    override fun contains(key: String): Boolean {
        return map.containsKey(key)
    }

    override fun edit(): SharedPreferences.Editor {
        return InMemoryEditor(this)
    }

    override fun registerOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener) {
        listeners.add(listener)
    }

    override fun unregisterOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener) {
        listeners.remove(listener)
    }

    internal class InMemoryEditor(private val preferences: InMemorySharedPreferences) : SharedPreferences.Editor {
        private val map: MutableMap<String, Any?>
        private val changes: MutableSet<String> = HashSet()
        private var changed: Boolean
        override fun putString(key: String, value: String?): SharedPreferences.Editor {
            map[key] = value
            changes.add(key)
            changed = true
            return this
        }

        override fun putStringSet(key: String, values: Set<String>?): SharedPreferences.Editor {
            map[key] = values
            changes.add(key)
            changed = true
            return this
        }

        override fun putInt(key: String, value: Int): SharedPreferences.Editor {
            map[key] = value
            changes.add(key)
            changed = true
            return this
        }

        override fun putLong(key: String, value: Long): SharedPreferences.Editor {
            map[key] = value
            changes.add(key)
            changed = true
            return this
        }

        override fun putFloat(key: String, value: Float): SharedPreferences.Editor {
            map[key] = value
            changes.add(key)
            changed = true
            return this
        }

        override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor {
            map[key] = value
            changes.add(key)
            changed = true
            return this
        }

        override fun remove(key: String): SharedPreferences.Editor {
            if (map.containsKey(key)) changed = true
            map.remove(key)
            changes.add(key)
            return this
        }

        override fun clear(): SharedPreferences.Editor {
            if (map.isNotEmpty()) changed = true
            changes.addAll(map.keys)
            map.clear()
            return this
        }

        override fun commit(): Boolean {
            apply()
            return true
        }

        override fun apply() {
            if (!changed) return
            preferences.map.clear()
            preferences.map.putAll(map)
            for (key in changes) {
                for (listener in preferences.listeners) {
                    listener.onSharedPreferenceChanged(preferences, key)
                }
            }
            changed = false
            changes.clear()
        }

        init {
            map = HashMap(preferences.map)
            changed = false
        }
    }

    companion object {
        fun fromPreferences(preferencesSource: Preferences): InMemorySharedPreferences {
            val preferences = InMemorySharedPreferences()
            preferences.copyFrom(preferencesSource)
            return preferences
        }
    }
}
