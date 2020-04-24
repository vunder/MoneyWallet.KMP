package ru.alexeystarchikov.moneywallet.helpers;

import java.math.BigDecimal;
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

    private static String getValueToken(String info, String name) {
        if (StringUtils.isEmpty(info))
            return null;

        StringTokenizer tokens = new StringTokenizer(info, "&");
        while (tokens.hasMoreTokens()) {
            StringTokenizer tokenPairs = new StringTokenizer(tokens.nextToken(), "=");
            if (tokenPairs.hasMoreTokens()) {
                String nameToken = tokenPairs.nextToken();
                if (!tokenPairs.hasMoreElements() || StringUtils.isEmpty(nameToken)) {
                    continue;
                }
                String valueToken = tokenPairs.nextToken();

                if (nameToken.toLowerCase().compareTo(name) == 0) {
                    return valueToken;
                }
            }
        }
        return null;
    }
}
