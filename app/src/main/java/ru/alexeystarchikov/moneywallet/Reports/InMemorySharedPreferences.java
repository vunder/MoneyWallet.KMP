package ru.alexeystarchikov.moneywallet.Reports;

import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class InMemorySharedPreferences implements SharedPreferences {
    private Map<String, Object> map = new HashMap<>();
    private HashSet<OnSharedPreferenceChangeListener> listeners = new HashSet<>();

    public static InMemorySharedPreferences fromSharedPreferences(SharedPreferences preferencesSource) {
        InMemorySharedPreferences preferences = new InMemorySharedPreferences();
        preferences.copyFrom(preferencesSource);
        return preferences;
    }

    private InMemorySharedPreferences() {
    }

    private void copyFrom(SharedPreferences source) {
        this.map.putAll(source.getAll());
    }

    public void copyTo(SharedPreferences source) {
        Editor editor = source.edit();
        editor.clear();
        for (String key : map.keySet()) {
            Object value = map.get(key);
            if (value instanceof Integer) {
                editor.putInt(key, (int) value);
            } else if (value instanceof Long) {
                editor.putLong(key, (long) value);
            } else if (value instanceof Float) {
                editor.putFloat(key, (float) value);
            } else if (value instanceof Boolean) {
                editor.putBoolean(key, (boolean) value);
            } else if (value instanceof String) {
                editor.putString(key, (String) value);
            } else if (value != null) {
                for (Type type : value.getClass().getGenericInterfaces()) {
                    if (type.toString().equals("java.util.Set<E>")) {
                        editor.putStringSet(key, (Set<String>) value);
                    }
                }
            }
        }
        editor.apply();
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
        listeners.add(listener);
    }

    @Override
    public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
        listeners.remove(listener);
    }

    static class InMemoryEditor implements Editor {
        private InMemorySharedPreferences preferences;
        private Map<String, Object> map;
        private Set<String> changes = new HashSet<>();
        private boolean changed;

        InMemoryEditor(InMemorySharedPreferences preferences) {
            this.preferences = preferences;
            map = new HashMap<>(preferences.map);
            changed = false;
        }

        @Override
        public Editor putString(String key, @Nullable String value) {
            map.put(key, value);
            changes.add(key);
            changed = true;
            return this;
        }

        @Override
        public Editor putStringSet(String key, @Nullable Set<String> values) {
            map.put(key, values);
            changes.add(key);
            changed = true;
            return this;
        }

        @Override
        public Editor putInt(String key, int value) {
            map.put(key, value);
            changes.add(key);
            changed = true;
            return this;
        }

        @Override
        public Editor putLong(String key, long value) {
            map.put(key, value);
            changes.add(key);
            changed = true;
            return this;
        }

        @Override
        public Editor putFloat(String key, float value) {
            map.put(key, value);
            changes.add(key);
            changed = true;
            return this;
        }

        @Override
        public Editor putBoolean(String key, boolean value) {
            map.put(key, value);
            changes.add(key);
            changed = true;
            return this;
        }

        @Override
        public Editor remove(String key) {
            if (map.containsKey(key))
                changed = true;
            map.remove(key);
            changes.add(key);
            return this;
        }

        @Override
        public Editor clear() {
            if (!map.isEmpty())
                changed = true;
            changes.addAll(map.keySet());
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
            if (!changed)
                return;

            preferences.map.clear();
            preferences.map.putAll(map);
            for (String key : changes) {
                for (OnSharedPreferenceChangeListener listener : preferences.listeners) {
                    listener.onSharedPreferenceChanged(preferences, key);
                }
            }
            changed = false;
            changes.clear();
        }
    }
}
