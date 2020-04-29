package ru.alexeystarchikov.moneywallet.Services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Locale;

import okhttp3.FormBody;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Encryption;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Services.Models.Token;
import ru.alexeystarchikov.moneywallet.Services.Models.UploadSession;
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class BackupWorker extends Worker {
    private static final String CHANNEL_ID = "database_backup_channel";
    private static final int SESSION_PART_SIZE = 327680;
    private static final String TAG = BackupWorker.class.getSimpleName();
    private static final String LAST_EXECUTED_TIME = "last_executed_time";

    public BackupWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        AppLanguageHelper.changeLanguage(context);
    }

    private Notification.Builder builder;
    private NotificationManagerCompat notificationManager;

    @NonNull
    @Override
    public Result doWork() {
        //Creating notification
        createNotificationChannel();
        builder = (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                        ? new Notification.Builder(getApplicationContext(), CHANNEL_ID)
                        : new Notification.Builder(getApplicationContext())
        )
                .setSmallIcon(R.drawable.ic_stat_tile)
                .setContentTitle(getString(R.string.notifications_backup_title))
                .setPriority(Notification.PRIORITY_DEFAULT)
                .setProgress(0, 0, true);
        notificationManager = NotificationManagerCompat.from(getApplicationContext());

        updateNotification(R.string.notifications_backup_preparing);

        //Getting refresh token
        SharedPreferences livePreferences = getApplicationContext().getSharedPreferences("com.microsoft.live", Context.MODE_PRIVATE);
        String refreshToken = livePreferences.getString("refresh_token", "");
        if (refreshToken.isEmpty()) {
            //No refresh token
            errorNotification(R.string.notifications_backup_error_need_to_sign_in);
            setProgressAsync(getResultData());
            return Result.success(getResultData());
        }

        OkHttpClient client = new OkHttpClient.Builder()
                .build();
        Gson gson = new GsonBuilder().create();

        //Refreshing token
        RequestBody tokenBody = new FormBody.Builder()
                .add("client_id", "000000004C0CA55A")
                .add("client_secret", "A1XEAyjRx3MqfuJUSIehurW93XL7QX2j")
                .add("redirect_uri", "https://login.live.com/oauth20_desktop.srf")
                .add("refresh_token", refreshToken)
                .add("grant_type", "refresh_token")
                .build();
        Request tokenRequest = new Request.Builder()
                .url("https://login.live.com/oauth20_token.srf")
                .post(tokenBody)
                .build();
        Token token;
        try {
            Response tokenResponse = client.newCall(tokenRequest).execute();
            if (tokenResponse.code() != 200 || tokenResponse.body() == null) {
                errorNotification(R.string.notifications_backup_error_sign_in_error);
                CrashesHelper.logError(tokenResponse, "Getting token");
                setProgressAsync(getResultData());
                return Result.retry();
            }
            token = gson.fromJson(tokenResponse.body().charStream(), Token.class);
            livePreferences.edit().putString("refresh_token", token.refreshToken).apply();
        } catch (IOException e) {
            e.printStackTrace();
            errorNotification(R.string.notifications_backup_error_sign_in_request_error);
            CrashesHelper.logError(e, "Getting token");
            setProgressAsync(getResultData());
            return Result.retry();
        }

        //Uploading file
        updateNotification(R.string.notifications_backup_sending_file);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd-HH-mm-ss", Locale.getDefault());
        String filename = String.format("%s-auto.sqlite", sdf.format(Calendar.getInstance(Locale.getDefault()).getTime()));
        //Creating upload session
        Request sessionRequest = new Request.Builder()
                .url("https://api.onedrive.com/v1.0/drive/root:/MoneyWallet/Backup/" + filename + ":/createUploadSession")
                .addHeader("Authorization", "bearer " + token.accessToken)
                .post(RequestBody.create(MediaType.get("application/json"), "{\"item\": {\"name\": \"" + filename + "\", \"@microsoft.graph.conflictBehavior\": \"rename\"}}"))
                .build();

        Response sessionResponse;
        try {
            sessionResponse = client.newCall(sessionRequest).execute();
            if (!sessionResponse.isSuccessful()) {
                if (sessionResponse.body() != null) {
                    Log.e(TAG, "Session create error:\n" + sessionResponse.body().string());
                }
                errorNotification(R.string.notifications_backup_error_session_response_error);
                CrashesHelper.logError(sessionResponse, "Create session");
                setProgressAsync(getResultData());
                return Result.retry();
            }
        } catch (IOException e) {
            e.printStackTrace();
            errorNotification(R.string.notifications_backup_error_session_request_error);
            CrashesHelper.logError(e, "Create session");
            setProgressAsync(getResultData());
            return Result.retry();
        }
        if (sessionResponse.body() == null) {
            errorNotification(R.string.notifications_backup_error_session_response_error);
            CrashesHelper.logError(sessionResponse, "Create session");
            setProgressAsync(getResultData());
            return Result.retry();
        }
        UploadSession uploadSession = gson.fromJson(sessionResponse.body().charStream(), UploadSession.class);
        byte[] bytes = prepareDatabaseBackup();
        //Uploading data by SESSION_PART_SIZE
        int position = 0;
        while (position < bytes.length) {
            int endPosition = Math.min(position + SESSION_PART_SIZE, bytes.length);
            byte[] part = Arrays.copyOfRange(bytes, position, endPosition);
            Request partRequest = new Request.Builder()
                    .url(uploadSession.uploadUrl)
                    .addHeader("Authorization", "bearer " + token.accessToken)
                    .addHeader("Content-Length", Integer.toString(part.length))
                    .addHeader("Content-Range", "bytes " + position + "-" + (endPosition - 1) + "/" + bytes.length)
                    .put(RequestBody.create(MediaType.get("application/x-binary"), part))
                    .build();
            Response partResponse;
            try {
                partResponse = client.newCall(partRequest).execute();
                position += SESSION_PART_SIZE;
                progressNotification(position, bytes.length);
                if (!partResponse.isSuccessful()) {
                    errorNotification(R.string.notifications_backup_error_send_part_response_error);
                    removeSession(client, uploadSession.uploadUrl, token.accessToken);
                    CrashesHelper.logError(partResponse, "Send part error");
                    setProgressAsync(getResultData());
                    return Result.retry();
                }
            } catch (IOException e) {
                e.printStackTrace();
                errorNotification(R.string.notifications_backup_error_send_part_request_error);
                removeSession(client, uploadSession.uploadUrl, token.accessToken);
                CrashesHelper.logError(e, "Send part exception");
                setProgressAsync(getResultData());
                return Result.retry();
            }
        }


//        Request uploadRequest = new Request.Builder()
//                .url("https://api.onedrive.com/v1.0/drive/root:/MoneyWallet/Backup/" + filename + ":/content")
//                .addHeader("Authorization", "bearer " + token.accessToken)
//                .put(RequestBody.create(MediaType.get("application/x-binary"), prepareDatabaseBackup()))
//                .build();
//        try {
//            Response uploadResponse = client.newCall(uploadRequest).execute();
//            if (uploadResponse.code() != 201 || uploadResponse.body() == null) {
//                builder
//                        .setContentText("Error while uploading file")
//                        .setProgress(0, 0, false);
//                notificationManager.notify(1, builder.build());
//                setProgressAsync(getResultData());
//                return Result.retry();
//            }
//        } catch (IOException e) {
//            e.printStackTrace();
//            builder
//                    .setContentText("Error sending uploading request")
//                    .setProgress(0, 0, false);
//            notificationManager.notify(1, builder.build());
//            setProgressAsync(getResultData());
//            return Result.retry();
//        }

        finishNotification();
        return Result.success(getResultData());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            String name = getString(R.string.notifications_backup_channel_name);
            String descriptionText = getString(R.string.notifications_backup_channel_description);
            int importance = NotificationManager.IMPORTANCE_DEFAULT;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setShowBadge(false);
            channel.setDescription(descriptionText);
            // Register the channel with the system
            NotificationManager notificationManager =
                    (NotificationManager) getApplicationContext().getSystemService(Context.NOTIFICATION_SERVICE);
            if (notificationManager != null)
                notificationManager.createNotificationChannel(channel);
        }
    }

    private byte[] prepareDatabaseBackup() {
        MoneyWalletDatabase database = MoneyWalletDatabase.createInstance(getApplicationContext());
        PreferencesHelper.backupValues(getApplicationContext(), database.getOptionDao());
        database.getOpenHelper().getWritableDatabase().execSQL("VACUUM;");
        database.close();
        InputStream is;
        byte[] data = null;
        try {
            is = new FileInputStream(getApplicationContext().getDatabasePath("moneywallet.sqlite"));
            data = Encryption.encrypt(is);
            is.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return data;
    }

    private void updateNotification(int messageId) {
        builder
                .setContentText(getString(messageId))
                .setOngoing(true)
                .setOnlyAlertOnce(true);
        notificationManager.notify(1, builder.build());
    }

    private void progressNotification(int progress, int max) {
        builder
                .setProgress(max, progress, false)
                .setOngoing(true)
                .setOnlyAlertOnce(true);
        notificationManager.notify(1, builder.build());
    }

    private void finishNotification() {
        builder
                .setContentText(getString(R.string.notifications_backup_done))
                .setProgress(0, 0, false)
                .setOngoing(false)
                .setOnlyAlertOnce(false)
                .setAutoCancel(true);
        notificationManager.notify(1, builder.build());
    }

    private void errorNotification(int messageId) {
        builder
                .setContentText(getString(messageId))
                .setProgress(0, 0, false)
                .setOngoing(false)
                .setOnlyAlertOnce(false)
                .setAutoCancel(true);
        notificationManager.notify(1, builder.build());
    }

    private void removeSession(OkHttpClient client, String url, String accessToken) {
        Request request = new Request.Builder()
                .url(url)
                .addHeader("Authorization", "bearer " + accessToken)
                .delete()
                .build();

        try {
            client.newCall(request).execute();
        } catch (IOException e) {
            Log.e(TAG, "removeSession error", e);
        }
    }

    private String getString(int stringId) {
        return getApplicationContext().getString(stringId);
    }

    private Data getResultData() {
        return new Data.Builder()
                .putLong(LAST_EXECUTED_TIME, Calendar.getInstance(Locale.getDefault()).getTimeInMillis())
                .build();
    }
}
