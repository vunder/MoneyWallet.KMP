package ru.alexeystarchikov.moneywallet.Reports;

import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class InMemorySharedPreferences implements SharedPreferences {
    private Map<String, Integer> intMap = new HashMap<>();
    private Map<String, Long> longMap = new HashMap<>();
    private Map<String, String> stringMap = new HashMap<>();
    private Map<String, Set<String>> stringSetMap = new HashMap<>();
    private Map<String, Boolean> booleanMap = new HashMap<>();
    private Map<String, Float> floatMap = new HashMap<>();

    public static SharedPreferences fromSharedPreferences(SharedPreferences preferencesSource) {
        InMemorySharedPreferences preferences = new InMemorySharedPreferences();
        preferences.copyFrom(preferencesSource);
        return preferences;
    }

    private InMemorySharedPreferences() {
    }

    private void copyFrom(SharedPreferences source) {
        Map<String, ?> all = source.getAll();
        for (String key : all.keySet()) {
            Object value = all.get(key);
            if (value instanceof Integer) {
                intMap.put(key, (Integer) value);
            } else if (value instanceof Long) {
                longMap.put(key, (Long) value);
            } else if (value instanceof String) {
                stringMap.put(key, (String) value);
            } else if (value instanceof Boolean) {
                booleanMap.put(key, (Boolean) value);
            } else if (value instanceof Float) {
                floatMap.put(key, (Float) value);
            } else if (value != null) {
                for (Type type : value.getClass().getGenericInterfaces()) {
                    if (type.toString().equals("java.util.Set<E>")) {
                        stringSetMap.put(key, (Set<String>) value);
                        break;
                    }
                }
            }
        }
    }

    @Override
    public Map<String, ?> getAll() {
        return null;
    }

    @Nullable
    @Override
    public String getString(String key, @Nullable String defValue) {
        String value = stringMap.get(key);
        if (value != null)
            return value;
        return defValue;
    }

    @Nullable
    @Override
    public Set<String> getStringSet(String key, @Nullable Set<String> defValues) {
        Set<String> value = stringSetMap.get(key);
        if (value != null)
            return value;
        return defValues;
    }

    @Override
    public int getInt(String key, int defValue) {
        Integer value = intMap.get(key);
        if (value != null)
            return value;
        return defValue;
    }

    @Override
    public long getLong(String key, long defValue) {
        Long value = longMap.get(key);
        if (value != null)
            return value;
        return defValue;
    }

    @Override
    public float getFloat(String key, float defValue) {
        Float value = floatMap.get(key);
        if (value != null)
            return value;
        return defValue;
    }

    @Override
    public boolean getBoolean(String key, boolean defValue) {
        Boolean value = booleanMap.get(key);
        if (value != null)
            return value;
        return defValue;
    }

    @Override
    public boolean contains(String key) {
        return intMap.containsKey(key) ||
                longMap.containsKey(key) ||
                stringMap.containsKey(key) ||
                stringSetMap.containsKey(key) ||
                booleanMap.containsKey(key) ||
                floatMap.containsKey(key);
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
        private Map<String, Integer> intMap = new HashMap<>();
        private Map<String, Long> longMap = new HashMap<>();
        private Map<String, String> stringMap = new HashMap<>();
        private Map<String, Set<String>> stringSetMap = new HashMap<>();
        private Map<String, Boolean> booleanMap = new HashMap<>();
        private Map<String, Float> floatMap = new HashMap<>();

        InMemoryEditor(InMemorySharedPreferences preferences) {
            this.preferences = preferences;
            intMap.putAll(preferences.intMap);
            longMap.putAll(preferences.longMap);
            stringMap.putAll(preferences.stringMap);
            stringSetMap.putAll(preferences.stringSetMap);
            booleanMap.putAll(preferences.booleanMap);
            floatMap.putAll(preferences.floatMap);
        }

        @Override
        public Editor putString(String key, @Nullable String value) {
            stringMap.put(key, value);
            return this;
        }

        @Override
        public Editor putStringSet(String key, @Nullable Set<String> values) {
            stringSetMap.put(key, values);
            return this;
        }

        @Override
        public Editor putInt(String key, int value) {
            intMap.put(key, value);
            return this;
        }

        @Override
        public Editor putLong(String key, long value) {
            longMap.put(key, value);
            return this;
        }

        @Override
        public Editor putFloat(String key, float value) {
            floatMap.put(key, value);
            return this;
        }

        @Override
        public Editor putBoolean(String key, boolean value) {
            booleanMap.put(key, value);
            return this;
        }

        @Override
        public Editor remove(String key) {
            intMap.remove(key);
            longMap.remove(key);
            stringMap.remove(key);
            stringSetMap.remove(key);
            booleanMap.remove(key);
            floatMap.remove(key);
            return this;
        }

        @Override
        public Editor clear() {
            intMap.clear();
            longMap.clear();
            stringMap.clear();
            booleanMap.clear();
            floatMap.clear();
            return this;
        }

        @Override
        public boolean commit() {
            apply();
            return true;
        }

        @Override
        public void apply() {
            preferences.intMap.clear();
            preferences.intMap.putAll(intMap);
            preferences.longMap.clear();
            preferences.longMap.putAll(longMap);
            preferences.stringMap.clear();
            preferences.stringMap.putAll(stringMap);
            preferences.stringSetMap.clear();
            preferences.stringSetMap.putAll(stringSetMap);
            preferences.booleanMap.clear();
            preferences.booleanMap.putAll(booleanMap);
            preferences.floatMap.clear();
            preferences.floatMap.putAll(floatMap);
        }
    }
}
