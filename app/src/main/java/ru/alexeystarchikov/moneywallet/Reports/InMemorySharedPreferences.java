package ru.alexeystarchikov.moneywallet.Reports;

import android.content.SharedPreferences;

import androidx.annotation.Nullable;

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
        return null;
    }

    @Override
    public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {

    }

    @Override
    public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {

    }
}
