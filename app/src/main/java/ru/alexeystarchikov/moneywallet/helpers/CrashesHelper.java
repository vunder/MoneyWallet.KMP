package ru.alexeystarchikov.moneywallet.helpers;

import com.microsoft.appcenter.crashes.Crashes;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import okhttp3.Response;

public class CrashesHelper {
    public static void logError(Response response, String source) {
        Map<String, String> properties = new HashMap<>();
        properties.put("Source", source);
        properties.put("Url", response.request().url().toString());
        for (String headerName : response.request().headers().names()) {
            properties.put(
                    "Header \"" + headerName + "\"",
                    response.request().headers().get(headerName)
            );
        }
        properties.put("Response code", Integer.toString(response.code()));
        if (response.body() != null) {
            try {
                properties.put("Response body", response.body().string());
            } catch (IOException e) {
                properties.put("Response body", "<Cannot read body>: " + e.toString());
                e.printStackTrace();
            }
        }
        Throwable throwable = new Exception("Request error");
        throwable.setStackTrace(Thread.currentThread().getStackTrace());
        logError(throwable, properties);
    }

    public static void logError(Throwable throwable, String source) {
        Map<String, String> properties = new HashMap<>();
        properties.put("Source", source);
        logError(throwable, properties);
    }

    public static void logError(Throwable throwable, Map<String, String> properties) {
        Crashes.trackError(throwable, properties, null);
    }
}
