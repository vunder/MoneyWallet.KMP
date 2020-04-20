package ru.alexeystarchikov.moneywallet.Services;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;

public class ScheduleExecutionWorker extends Worker {
    public ScheduleExecutionWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        AppLanguageHelper.changeLanguage(context);
    }

    @NonNull
    @Override
    public Result doWork() {
        return Result.success();
    }
}
