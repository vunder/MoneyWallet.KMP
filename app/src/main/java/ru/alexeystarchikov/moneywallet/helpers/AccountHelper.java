package ru.alexeystarchikov.moneywallet.helpers;

import android.text.TextUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.StringTokenizer;

import ru.alexeystarchikov.moneywallet.StringUtils;

public class AccountHelper<T> {
    public static <T> T getValue(String info, String name, T defaultValue) {
        String valueToken = getValueToken(info, name);
        if (StringUtils.isEmpty(valueToken))
            return defaultValue;

        if (defaultValue instanceof BigDecimal) {
            return (T) BigDecimal.valueOf(Double.parseDouble(valueToken));
        } else if (defaultValue instanceof Double) {
            return (T) (Double) Double.parseDouble(valueToken);
        } else if (defaultValue instanceof String) {
            return (T) valueToken;
        }

        return defaultValue;
    }

    public static BigDecimal getAmountValue(String info, String name, BigDecimal defaultValue) {
        String valueToken = getValueToken(info, name);
        if (StringUtils.isEmpty(valueToken))
            return defaultValue;

        try {
            return BigDecimal.valueOf(Double.parseDouble(valueToken));
        } catch (NumberFormatException e) {
            CrashesHelper.logError(e, "AccountHelper.getAmountValue");
            return defaultValue;
        }
    }

    public static <T> String setValue(String info, String name, T value) {
        if (StringUtils.isEmpty(info))
            return name + "=" + getStringValue(value);

        StringTokenizer tokens = new StringTokenizer(info, "&");
        List<String> pairs = new ArrayList<>();
        while (tokens.hasMoreTokens()) {
            String pair = tokens.nextToken();
            StringTokenizer tokenPairs = new StringTokenizer(pair, "=");
            if (tokenPairs.hasMoreTokens()) {
                String nameToken = tokenPairs.nextToken();
                if (StringUtils.isEmpty(nameToken)) {
                    continue;
                }
                if (nameToken.compareTo(name) == 0 && tokenPairs.hasMoreElements()) {
                    if (value != null)
                        pairs.add(name + "=" + getStringValue(value));
                } else {
                    pairs.add(pair);
                }
            }
        }
        return TextUtils.join("&", pairs);
    }

    private static String getValueToken(String info, String name) {
        if (StringUtils.isEmpty(info))
            return null;

        StringTokenizer tokens = new StringTokenizer(info, "&");
        while (tokens.hasMoreTokens()) {
            StringTokenizer tokenPairs = new StringTokenizer(tokens.nextToken(), "=");
            if (tokenPairs.hasMoreTokens()) {
                String nameToken = tokenPairs.nextToken();
                if (StringUtils.isEmpty(nameToken)) {
                    continue;
                }
                if (nameToken.compareTo(name) == 0 && tokenPairs.hasMoreElements()) {
                    return tokenPairs.nextToken();
                }
            }
        }
        return null;
    }

    private static <T> String getStringValue(T value) {
        if (value instanceof BigDecimal) {
            return Double.toString(((BigDecimal) value).doubleValue());
        } else if (value instanceof String) {
            return (String) value;
        }
        return value.toString();
    }
}
