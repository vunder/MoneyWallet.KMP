package ru.alexeystarchikov.moneywallet.Reports.Widget;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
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
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel;
import ru.alexeystarchikov.moneywallet.Reports.Widget.Renders.BarChartRenderInterface;
import ru.alexeystarchikov.moneywallet.Reports.Widget.Renders.LineChartRenderInterface;
import ru.alexeystarchikov.moneywallet.Reports.Widget.Renders.PieChartRenderInterface;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper;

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
        int mode = inputData.getInt("mode", -1);
        if (StringUtils.isEmpty(className) || mode < 0)
            return Result.failure();

        List<? extends ChartItem> chartItems;
        Class<? extends CustomReportViewModel> clazz;
        try {
            clazz = Class.forName(className).asSubclass(CustomReportViewModel.class);
        } catch (ClassNotFoundException e) {
            return Result.failure();
        }
        MoneyWalletDatabase database = MoneyWalletDatabase.Companion.createInstance(getApplicationContext());
        try {
            Constructor<? extends CustomReportViewModel> ctor = clazz.getConstructor(MoneyWalletDatabase.class);
            CustomReportViewModel vm = ctor.newInstance(database);
            ReportPresenter reportPresenter = new ReportPresenter(clazz, name, "", config);
            vm.setPresenter(reportPresenter, getApplicationContext());
            vm.updateInternal();
            chartItems = vm.chartItems().getValue();
        } catch (IllegalAccessException | InstantiationException | InvocationTargetException | NoSuchMethodException e) {
            return Result.failure();
        } finally {
            database.close();
        }

        if (chartItems == null || chartItems.isEmpty())
            return Result.failure();

        String renderClassName = className.replace(".ViewModels.", ".Widget.Renders.").replace("ViewModel", "Render");
        Class<?> renderClazz;
        try {
            renderClazz = Class.forName(renderClassName);
        } catch (ClassNotFoundException e) {
            renderClazz = null;
        }
        if (renderClazz == null)
            return Result.failure();

        Bitmap bitmap = null;
        try {
            int imageWidth = inputData.getInt("width", 100) * 2;
            int imageHeight = inputData.getInt("height", 100) * 2;
            bitmap = Bitmap.createBitmap(imageWidth, imageHeight, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            int backgroundColor = ReportWidgetConfigureActivity.Companion.loadBackgroundColor(getApplicationContext(), widgetId);
            if (backgroundColor != 0) {
                Paint fill = new Paint();
                fill.setStyle(Paint.Style.FILL);
                fill.setColor(backgroundColor);
                canvas.drawRect(0, 0, imageWidth, imageHeight, fill);
            }

            Object render;
            try {
                render = renderClazz.getConstructor().newInstance();
            } catch (IllegalAccessException | InstantiationException | InvocationTargetException | NoSuchMethodException e) {
                return Result.failure();
            }

            switch (mode) {
                case 0:
                    ((LineChartRenderInterface) render).renderLineChart(chartItems, canvas);
                    break;
                case 1:
                    ((BarChartRenderInterface) render).renderBarChart(chartItems, canvas);
                    break;
                case 2:
                    ((PieChartRenderInterface) render).renderPieChart(chartItems, canvas);
                    break;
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
                CrashesHelper.logError(e, "ReportUpdateWorker.saveImageToFile");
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
