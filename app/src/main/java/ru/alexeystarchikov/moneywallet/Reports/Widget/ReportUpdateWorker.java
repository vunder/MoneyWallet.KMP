package ru.alexeystarchikov.moneywallet.Reports.Widget;

import android.content.Context;

import androidx.annotation.NonNull;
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
        return Result.success();
    }
}
