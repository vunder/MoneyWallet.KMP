package ru.alexeystarchikov.moneywallet.helpers;

import android.text.TextUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringTokenizer;

import ru.alexeystarchikov.moneywallet.StringUtils;

public class MapHelper {
    public static Map<String, String> unpack(String value) {
        Map<String, String> map = new LinkedHashMap<>();
        StringTokenizer tokens = new StringTokenizer(value, "&");
        while (tokens.hasMoreTokens()) {
            String pair = tokens.nextToken();
            StringTokenizer tokenPairs = new StringTokenizer(pair, "=");
            if (tokenPairs.hasMoreTokens()) {
                String nameToken = tokenPairs.nextToken();
                if (StringUtils.isEmpty(nameToken)) {
                    continue;
                }
                if (tokenPairs.hasMoreTokens()) {
                    map.put(nameToken, tokenPairs.nextToken());
                }
            }
        }
        return map;
    }

    public static <KT, VT> String pack(Map<KT, VT> map) {
        List<String> pairs = new ArrayList<>();
        for (KT key : map.keySet()) {
            VT value = map.get(key);
            pairs.add(key.toString() + "=" + (value != null ? value.toString() : ""));
        }
        return TextUtils.join("&", pairs);
    }
}
