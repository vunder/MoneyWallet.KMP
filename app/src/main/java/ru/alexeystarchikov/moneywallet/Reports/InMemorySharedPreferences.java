package ru.alexeystarchikov.moneywallet.Reports;

import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class InMemorySharedPreferences implements SharedPreferences {
    private Map<String, Object> map = new HashMap<>();

    public static SharedPreferences fromSharedPreferences(SharedPreferences preferencesSource) {
        InMemorySharedPreferences preferences = new InMemorySharedPreferences();
        preferences.copyFrom(preferencesSource);
        return preferences;
    }

    private InMemorySharedPreferences() {
    }

    private void copyFrom(SharedPreferences source) {
        this.map.putAll(source.getAll());
    }

    @Override
    public Map<String, ?> getAll() {
        return new HashMap<>(map);
    }

    @Nullable
    @Override
    public String getString(String key, @Nullable String defValue) {
        Object value = map.get(key);
        if (value != null)
            return (String) value;
        return defValue;
    }

    @Nullable
    @Override
    public Set<String> getStringSet(String key, @Nullable Set<String> defValues) {
        Object value = map.get(key);
        if (value != null)
            return (Set<String>) value;
        return defValues;
    }

    @Override
    public int getInt(String key, int defValue) {
        Object value = map.get(key);
        if (value != null)
            return (int) value;
        return defValue;
    }

    @Override
    public long getLong(String key, long defValue) {
        Object value = map.get(key);
        if (value != null)
            return (long) value;
        return defValue;
    }

    @Override
    public float getFloat(String key, float defValue) {
        Object value = map.get(key);
        if (value != null)
            return (float) value;
        return defValue;
    }

    @Override
    public boolean getBoolean(String key, boolean defValue) {
        Object value = map.get(key);
        if (value != null)
            return (boolean) value;
        return defValue;
    }

    @Override
    public boolean contains(String key) {
        return map.containsKey(key);
    }

    @Override
    public Editor edit() {
        return new InMemoryEditor(this);
    }

    @Override
    public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {

    }

    @Override
    public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {

    }

    static class InMemoryEditor implements Editor {
        private InMemorySharedPreferences preferences;
        private Map<String, Object> map = new HashMap<>();

        InMemoryEditor(InMemorySharedPreferences preferences) {
            this.preferences = preferences;
            map.putAll(preferences.map);
        }

        @Override
        public Editor putString(String key, @Nullable String value) {
            map.put(key, value);
            return this;
        }

        @Override
        public Editor putStringSet(String key, @Nullable Set<String> values) {
            map.put(key, values);
            return this;
        }

        @Override
        public Editor putInt(String key, int value) {
            map.put(key, value);
            return this;
        }

        @Override
        public Editor putLong(String key, long value) {
            map.put(key, value);
            return this;
        }

        @Override
        public Editor putFloat(String key, float value) {
            map.put(key, value);
            return this;
        }

        @Override
        public Editor putBoolean(String key, boolean value) {
            map.put(key, value);
            return this;
        }

        @Override
        public Editor remove(String key) {
            map.remove(key);
            return this;
        }

        @Override
        public Editor clear() {
            map.clear();
            return this;
        }

        @Override
        public boolean commit() {
            apply();
            return true;
        }

        @Override
        public void apply() {
            preferences.map.clear();
            preferences.map.putAll(map);
        }
    }
}
