package ru.alexeystarchikov.moneywallet.Reports.Widget;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.StringUtils;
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

        int widgetId = inputData.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
        String name = inputData.getString("name");
        String className = inputData.getString("class");
        String config = inputData.getString("config");
        if (StringUtils.isEmpty(className))
            return Result.failure();

        List<? extends ChartItem> chartItems;
        Class<? extends CustomReportViewModel> clazz;
        try {
            clazz = Class.forName(className).asSubclass(CustomReportViewModel.class);
        } catch (ClassNotFoundException e) {
            return Result.failure();
        }
        MoneyWalletDatabase database = MoneyWalletDatabase.createInstance(getApplicationContext());
        try {
            Constructor<? extends CustomReportViewModel> ctor = clazz.getConstructor(MoneyWalletDatabase.class);
            CustomReportViewModel vm = ctor.newInstance(database);
            ReportPresenter reportPresenter = new ReportPresenter(clazz, name, "", config);
            vm.setPresenter(reportPresenter, getApplicationContext());
            vm.updateInternal();
            chartItems = vm.getReportItems();
        } catch (IllegalAccessException | InstantiationException | InvocationTargetException | NoSuchMethodException e) {
            return Result.failure();
        } finally {
            database.close();
        }

        if (chartItems == null || chartItems.isEmpty())
            return Result.failure();

        Bitmap bitmap = null;
        try {
            int imageWidth = inputData.getInt("width", 100);
            int imageHeight = inputData.getInt("height", 100);
            int barWidth = imageWidth / chartItems.size();
            imageWidth = barWidth * chartItems.size();
            bitmap = Bitmap.createBitmap(imageWidth, imageHeight, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            BigDecimal maxValue = chartItems.get(0).Value;
            for (int i = 1; i < chartItems.size(); ++i) {
                maxValue = maxValue.max(chartItems.get(i).Value);
            }
            Paint fillPaint = new Paint();
            fillPaint.setColor(Color.RED);
            fillPaint.setAlpha(150);
            fillPaint.setStyle(Paint.Style.FILL);
            Paint strokePaint = new Paint();
            strokePaint.setColor(Color.RED);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(1);
            for (int i = 0; i < chartItems.size(); ++i) {
                int l = i * barWidth;
                int r = (i + 1) * barWidth;
                canvas.drawRect(l, imageHeight, r, imageHeight - chartItems.get(i).Value.divide(maxValue, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight)).intValue(), fillPaint);
                canvas.drawRect(l, imageHeight, r, imageHeight - chartItems.get(i).Value.divide(maxValue, MathContext.DECIMAL128).multiply(BigDecimal.valueOf(imageHeight)).intValue(), strokePaint);
            }

            File file = new File(getApplicationContext().getFilesDir(), widgetId + ".png");
            if (!file.exists()) {
                try {
                    if (!file.createNewFile())
                        return Result.failure();
                } catch (IOException e) {
                    return Result.failure();
                }
            }
            FileOutputStream stream;
            try {
                stream = new FileOutputStream(file);
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
            } catch (FileNotFoundException e) {
                e.printStackTrace();
                return Result.failure();
            }
        } finally {
            if (bitmap != null)
                bitmap.recycle();
        }

        Intent intent = new Intent(getApplicationContext(), ReportWidget.class);
        intent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
        getApplicationContext().sendBroadcast(intent);

        return Result.success();
    }
}
