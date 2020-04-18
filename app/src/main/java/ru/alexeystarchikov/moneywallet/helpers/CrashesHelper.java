package ru.alexeystarchikov.moneywallet.helpers;

import com.microsoft.appcenter.crashes.Crashes;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

import okhttp3.Response;
import ru.alexeystarchikov.moneywallet.BuildConfig;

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
        call(throwable, properties);
    }

    private static void call(Throwable throwable, Map<String, String> properties) {
        if (trackMethod == null)
            findMethod();
        if (trackMethod != null) {
            try {
                if (properties != null) {
                    properties.put("Version", BuildConfig.VERSION_NAME);
                    properties.put("Code", Integer.toString(BuildConfig.VERSION_CODE));
                }
                trackMethod.invoke(null, throwable, properties);
            } catch (IllegalAccessException | InvocationTargetException e) {
                e.printStackTrace();
            }
        }
    }

    private static void findMethod() {
        for (Method method : Crashes.class.getDeclaredMethods()) {
            if (method.getName().equals("trackException") && method.getGenericParameterTypes().length == 2) {
                method.setAccessible(true);
                trackMethod = method;
                break;
            }
        }
    }

    private static Method trackMethod = null;
}
