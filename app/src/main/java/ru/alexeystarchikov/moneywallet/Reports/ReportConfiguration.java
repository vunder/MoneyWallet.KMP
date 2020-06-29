package ru.alexeystarchikov.moneywallet.Reports;

import android.content.SharedPreferences;
import android.text.TextUtils;

import com.microsoft.appcenter.crashes.Crashes;

import java.lang.reflect.Type;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import ru.alexeystarchikov.moneywallet.Reports.Models.ConfirmStatus;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportDateRange;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportFrequency;
import ru.alexeystarchikov.moneywallet.StringUtils;

public class ReportConfiguration implements SharedPreferences.OnSharedPreferenceChangeListener {
    public interface OnChangeListener {
        void onChange();
    }

    private SharedPreferences preferences;
    private boolean changed;
    private OnChangeListener changeListener;

    public ReportConfiguration(SharedPreferences preferences) {
        this.preferences = preferences;
        this.preferences.registerOnSharedPreferenceChangeListener(this);
    }

    public ReportDateRange getDateRange(ReportDateRange defaultRange) {
        ReportDateRange range = ReportDateRange.values()[preferences.getInt(DateRangeName, defaultRange.ordinal())];
        if (range == ReportDateRange.Custom &&
                (!preferences.contains(DateRangeStartName) || !preferences.contains(DateRangeEndName))) {
            return defaultRange;
        }
        return range;
    }

    public boolean changed() {
        return changed;
    }

    public void saveTo(SharedPreferences preferences) {
        SharedPreferences.Editor editor = preferences.edit();
        editor.clear();
        Map<String, ?> map = this.preferences.getAll();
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
        changed = false;
    }

//    public ReportDateRange getDateRange() {
//        return getDateRange(ReportDateRange.Months3);
//    }
//
//    public boolean isAllTheTime() {
//        return getDateRange() == ReportDateRange.AllTheTime;
//    }

    public boolean isAllTheTime(ReportDateRange defaultRange) {
        return getDateRange(defaultRange) == ReportDateRange.AllTheTime;
    }

    public void getDateRange(Date[] dates, ReportDateRange defaultRange) {
        ReportDateRange range = getDateRange(defaultRange);
        if (range == ReportDateRange.Custom && preferences.contains(DateRangeStartName) && preferences.contains(DateRangeEndName)) {
            try {
                dates[0] = parseDate(preferences.getString(DateRangeStartName, ""));
                dates[1] = parseDate(preferences.getString(DateRangeEndName, ""));
            } catch (ParseException e) {
                Map<String, String> properties = new HashMap<String, String>(){{
                    put("Source", "ReportConfiguration.getDateRange");
                    put("defaultRange", defaultRange.toString());
                    put("range", range.toString());
                    put("DateRangeStart", preferences.getString(DateRangeStartName, ""));
                    put("DateRangeEnd", preferences.getString(DateRangeEndName, ""));
                }};
                Crashes.trackError(e, properties, null);
            }
        } else {
            getDateRange(defaultRange).getDates(dates);
        }
    }

    private final String fullPattern = "yyyy-MM-dd'T'HH:mm:ss.SSS";

    private Date parseDate(String dateValue) throws ParseException {
        if (StringUtils.isEmpty(dateValue)) {
            return Calendar.getInstance(Locale.getDefault()).getTime();
        }
        String shortPattern = "yyyy-MM-dd'T'HH:mm:ss";
        if (dateValue.length() + 2 == shortPattern.length()) {
            return new SimpleDateFormat(shortPattern, Locale.getDefault()).parse(dateValue);
        }
        return new SimpleDateFormat(fullPattern, Locale.getDefault()).parse(dateValue);
    }

    public void setDateRange(ReportDateRange value, ReportDateRange defaultValue) {
        SharedPreferences.Editor editor = preferences.edit();
        if (value == defaultValue) {
            editor.remove(DateRangeName);
        } else {
            editor.putInt(DateRangeName, value.ordinal());
        }
        if (value != ReportDateRange.Custom) {
            editor.remove(DateRangeStartName).remove(DateRangeEndName);
        }
        editor.apply();
    }

    public void setDates(Date[] value) {
        if (value.length == 2 && value[0] != null && value[1] != null) {
            preferences.edit()
                    .putString(
                            DateRangeStartName,
                            new SimpleDateFormat(fullPattern, Locale.getDefault()).format(value[0])
                    )
                    .putString(
                            DateRangeEndName,
                            new SimpleDateFormat(fullPattern, Locale.getDefault()).format(value[1])
                    )
                    .apply();
        }
    }

    public int getCurrencyId() {
        return preferences.getInt(CurrencyIdName, -1);
    }

    public void setCurrencyId(int value) {
        preferences.edit().putInt(CurrencyIdName, value).apply();
    }

    private int[] getArray(String name) {
        if (preferences.contains(name)) {
            String value = preferences.getString(name, "");
            // !StringUtils.isEmpty(value)) {
            if (value.isEmpty()) {
                return new int[0];
            }
            String[] set = value.split(",");
            int[] accounts = new int[set.length];
            if (set.length > 0) {
                int index = 0;
                for (String string : set) {
                    accounts[index++] = Integer.parseInt(string);
                }
            }
            return accounts;
        }
        return null;
    }

    private void setArray(String name, int[] value) {
        if (value == null) {// || value.length == 0) {
            preferences.edit().remove(name).apply();
        } else {
            List<String> items = new ArrayList<>();
            for (int val : value) {
                items.add(Integer.toString(val));
            }
            preferences.edit().putString(name, TextUtils.join(",", items)).apply();
        }
    }

    public int[] getAccounts() {
        return getArray(AccountsName);
    }

    public void setAccounts(int[] value) {
        setArray(AccountsName, value);
    }

    public int[] getReceivers() {
        return getArray(ReceiversName);
    }

    public void setReceivers(int[] value) {
        setArray(ReceiversName, value);
    }

    public boolean considerEmptyReceiver() {
        return preferences.getBoolean(IncludeEmptyReceiverName, true);
    }

    public void setConsiderEmptyReceiver(boolean value) {
        preferences.edit().putBoolean(IncludeEmptyReceiverName, value).apply();
    }

    public int[] getCategories() {
        return getArray(CategoriesName);
    }

    public void setCategories(int[] value) {
        setArray(CategoriesName, value);
    }

    public boolean considerEmptyCategory() {
        return preferences.getBoolean(IncludeEmptyCategoryName, true);
    }

    public void setConsiderEmptyCategory(boolean value) {
        preferences.edit().putBoolean(IncludeEmptyCategoryName, value).apply();
    }

    public int[] getProjects() {
        return getArray(ProjectsName);
    }

    public void setProjects(int[] value) {
        setArray(ProjectsName, value);
    }

    public int[] getTags() {
        return getArray(TagsName);
    }

    public void setTags(int[] value) {
        setArray(TagsName, value);
    }

    public boolean withoutTags() {
        return preferences.getBoolean(WithoutTagsName, true);
    }

    public void setWithoutTags(boolean value) {
        preferences.edit().putBoolean(WithoutTagsName, value).apply();
    }

    public boolean considerEmptyProject() {
        return preferences.getBoolean(IncludeEmptyProjectName, true);
    }

    public void setConsiderEmptyProject(Boolean value) {
        SharedPreferences.Editor editor = preferences.edit();
        if (value != null) {
            editor.putBoolean(IncludeEmptyProjectName, value);
        } else {
            editor.remove(IncludeEmptyProjectName);
        }
        editor.apply();
    }

    public ConfirmStatus confirmation() {
        return ConfirmStatus.values()[preferences.getInt(ConfirmStatusName, 0)];
    }

    void setConfirmStatus(ConfirmStatus value) {
        preferences.edit().putInt(ConfirmStatusName, value.ordinal()).apply();
    }

    public ReportFrequency reportFrequency(ReportFrequency defaultFrequency) {
        return ReportFrequency.values()[preferences.getInt(ReportFrequencyName, defaultFrequency.ordinal())];
    }

    void setReportFrequency(ReportFrequency reportFrequency) {
        preferences.edit().putInt(ReportFrequencyName, reportFrequency.ordinal()).apply();
    }

    public int getAccountId() {
        return preferences.getInt(AccountIdName, 0);
    }

    public void setAccountId(int value) {
        preferences.edit().putInt(AccountIdName, value).apply();
    }

    public boolean includeSubcategories() {
        return preferences.getBoolean(IncludeSubcategoriesName, false);
    }

    void setIncludeSubcategories(boolean value) {
        preferences.edit().putBoolean(IncludeSubcategoriesName, value).apply();
    }

    public boolean splitCategories() {
        return preferences.getBoolean(SplitCategoriesName, false);
    }

    void setSplitCategories(boolean value) {
        preferences.edit().putBoolean(SplitCategoriesName, value).apply();
    }

    public boolean splitProjects() {
        return preferences.getBoolean(SplitProjectsName, false);
    }

    public void setSplitProjects(boolean value) {
        preferences.edit().putBoolean(SplitProjectsName, value).apply();
    }

    public SharedPreferences getPreferences() {
        return preferences;
    }

    public static final String DateRangeName = "DateRangeType";
    public static final String DateRangeStartName = "DateRangeStart";
    public static final String DateRangeEndName = "DateRangeEnd";
    public static final String CurrencyIdName = "CurrencyID";
    public static final String AccountsName = "Accounts";
    public static final String ReceiversName = "Receivers";
    public static final String TagsName = "Tags";
    public static final String CategoriesName = "Categories";
    public static final String ProjectsName = "Projects";
    public static final String IncludeEmptyReceiverName = "IncludeEmptyReceiver";
    public static final String IncludeEmptyCategoryName = "IncludeEmptyCategory";
    public static final String IncludeEmptyProjectName = "IncludeEmptyProject";
    public static final String ConfirmStatusName = "TransactionConfirmStatus";
    public static final String ReportFrequencyName = "DatePeriod";
    public static final String AccountIdName = "AccountID";
    public static final String IncludeSubcategoriesName = "IncludeSubcategories";
    public static final String SplitCategoriesName = "SplitCategories";
    public static final String SplitProjectsName = "SplitProjects";
    public static final String WithoutTagsName = "WithoutTags";

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        changed = true;
        raiseChanged();
    }

    public void setOnChangeListener(OnChangeListener listener) {
        this.changeListener = listener;
    }

    private void raiseChanged() {
        if (changeListener != null) {
            changeListener.onChange();
        }
    }
}
