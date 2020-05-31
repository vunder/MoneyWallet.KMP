package ru.alexeystarchikov.moneywallet.Reports.Widget;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;

public class ReportUpdateWorker extends Worker {
    public static final String JOB_UNIQUE_NAME = "reportUpdate";

    public ReportUpdateWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        AppLanguageHelper.changeLanguage(context);
    }

    @NonNull
    @Override
    public Result doWork() {
        Data inputData = getInputData();
        Log.d(
                "ReportUpdateWorker",
                "id=" + inputData.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, 0) +
                        "\nname=" + inputData.getString("name") +
                        "\nconfig=" + inputData.getString("config") +
                        "\nclass=" + inputData.getString("class")
        );
        return Result.success();
    }
}
