package ru.alexeystarchikov.moneywallet.helpers;

import com.microsoft.appcenter.crashes.Crashes;
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import okhttp3.Response;
import ru.alexeystarchikov.moneywallet.StringUtils;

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
        String body = null;
        if (response.body() != null) {
            try {
                body = response.body().string();
                properties.put("Response body", body);
            } catch (IOException e) {
                properties.put("Response body", "<Cannot read body>: " + e.toString());
                e.printStackTrace();
            }
        }
        Throwable throwable = new Exception("Request error");
        throwable.setStackTrace(Thread.currentThread().getStackTrace());
        logError(throwable, properties);
        Iterable<ErrorAttachmentLog> attachments = null;
        if (!StringUtils.isEmpty(body)) {
            ErrorAttachmentLog content = ErrorAttachmentLog.attachmentWithText(body, "response.txt");
            attachments = Collections.singleton(content);
        }
        Crashes.trackError(throwable, properties, attachments);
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
