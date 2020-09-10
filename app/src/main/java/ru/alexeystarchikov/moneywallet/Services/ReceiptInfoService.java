package ru.alexeystarchikov.moneywallet.Services;

import android.util.Log;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.annotations.Expose;
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import io.reactivex.Single;
import io.reactivex.schedulers.Schedulers;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okio.Buffer;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava2.RxJava2CallAdapterFactory;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.Path;
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper;

public class ReceiptInfoService {

    private static final String TAG = ReceiptInfoService.class.getSimpleName();

    public static class LoginData {
        LoginData(String inn, String password) {
            this.inn = inn;
            this.password = password;
        }

        final String inn;
        final String client_secret = "IyvrAbKt9h/8p6a7QPh8gpkXYQ4=";
        final String password;
    }

    public static class SessionInfo {
        public String sessionId;
        public String refresh_token;
    }

    public static class QRInfo {
        public QRInfo(String qr) {
            this.qr = qr;
        }

        public String qr;
    }

    public static class ReceiptInfo {
        public String kind;
        public String id;
        public int status;
    }

    public static class Receipt {
        //        public Date dateTime;
        public String user;
        double totalSum;
        double cashTotalSum;
        double ecashTotalSum;
        int taxationType;
        public ReceiptItem[] items;
        @Expose(deserialize = false, serialize = false)
        public boolean skipError;
    }

    public static class ReceiptItem {
        public String name;
        public double sum;
        public double quantity;
        public double price;
    }

    public static class Document {
        Receipt receipt;
    }

    public static class Ticket {
        Document document;
    }

    public static class RootObject {
        Ticket ticket;
    }

    public interface FNSApi {
        @POST("/v2/mobile/users/lkfl/auth")
        @Headers({"Device-Id: 7C82010F-16CC-446B-8F66-FC4080C66521", "Device-OS: iOS"})
        Call<SessionInfo> login(@Body LoginData data);

        @POST("/v2/ticket")
        @Headers({"Device-Id: 7C82010F-16CC-446B-8F66-FC4080C66521", "Device-OS: iOS"})
        Call<ReceiptInfo> getTicket(@Header("sessionId") String sessionId, @Body QRInfo qr);

        @GET("v2/tickets/{ticket}")
        @Headers({"Device-Id: 7C82010F-16CC-446B-8F66-FC4080C66521", "Device-OS: iOS"})
        Call<RootObject> getReceipt(@Header("sessionId") String sessionId, @Path("ticket") String ticket);
    }

    private static final String BASE_URL = "https://irkkt-mobile.nalog.ru:8888/";
    private static final String DATE_FORMAT = "yyyy-MM-dd'T'HH:mm";

    private FNSApi mApi;

    public ReceiptInfoService() {
        Gson gson = new GsonBuilder()
                .setDateFormat(DATE_FORMAT)
                .create();

        OkHttpClient okHttpClient = new OkHttpClient.Builder()
                .addInterceptor(chain -> {
                    Request request = chain.request();
                    okhttp3.Response response = chain.proceed(request);

                    if (!response.isSuccessful()) {
                        final Request reqCopy = request.newBuilder().build();
                        final Buffer buffer = new Buffer();
                        reqCopy.body().writeTo(buffer);
                        String requestJson = buffer.readUtf8();
                        final okhttp3.Response respCopy = response.newBuilder().build();
                        buffer.clear();
                        String responseJson = respCopy.body().string();
                        CrashesHelper.logError(response, "ReceiptInfoService -> Interceptor", ErrorAttachmentLog.attachmentWithText(requestJson, "request.json"), ErrorAttachmentLog.attachmentWithText(responseJson, "response.json"));
                    }

                    // todo deal with the issues the way you need to
//                    if (response.code() == 500) {
//                            startActivity(
//                                    new Intent(
//                                            ErrorHandlingActivity.this,
//                                            ServerIsBrokenActivity.class
//                                    )
//                            );
//
//                        return response;
//                    }

                    return response;
                })
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .addCallAdapterFactory(RxJava2CallAdapterFactory.createWithScheduler(Schedulers.io()))
                .build();
        mApi = retrofit.create(FNSApi.class);
    }

    public Single<String> login(String login, String password) {
        JsonObject paramObject = new JsonObject();
        paramObject.addProperty("inn", "781145690085");// login);
        paramObject.addProperty("client_secret", "IyvrAbKt9h/8p6a7QPh8gpkXYQ4=");
        paramObject.addProperty("password", "5lauhG7m%");//password);

        LoginData data = new LoginData(login, password);
        return Single.create(s -> mApi.login(data).enqueue(new Callback<SessionInfo>() {
            @Override
            public void onResponse(@NonNull Call<SessionInfo> call, @NonNull Response<SessionInfo> response) {
                s.onSuccess(response.body() != null ? response.body().sessionId : "");
            }

            @Override
            public void onFailure(@NonNull Call<SessionInfo> call, @NonNull Throwable t) {
                s.onError(t);
            }
        }));
    }

    public Single<String> getTicket(String sessionId, String qr) {
        return Single.create(s -> mApi.getTicket(sessionId, new QRInfo(qr))
                .enqueue(new Callback<ReceiptInfo>() {
                    @Override
                    public void onResponse(@NonNull Call<ReceiptInfo> call, @NonNull Response<ReceiptInfo> response) {
                        s.onSuccess(response.body() != null ? response.body().id : "");
                    }

                    @Override
                    public void onFailure(@NonNull Call<ReceiptInfo> call, @NonNull Throwable t) {
                        s.onError(t);
                    }
                }));
    }

    public Single<Receipt> getReceipt(String sessionId, String ticket) {
        return Single.create(s -> {
            Log.d(TAG, "sending getReceipt request");
            mApi.getReceipt(sessionId, ticket)
                    .enqueue(new Callback<RootObject>() {
                        @Override
                        public void onResponse(@NonNull Call<RootObject> call, @NonNull Response<RootObject> response) {
                            if (response.body() != null) {
                                Receipt receipt;
                                if (response.body().ticket != null && response.body().ticket.document != null && response.body().ticket.document.receipt != null) {
                                    receipt = response.body().ticket.document.receipt;
                                    int sign = receipt.taxationType == 1 ? -1 : 1;
                                    receipt.totalSum /= 100d * sign;
                                    receipt.cashTotalSum /= 100d * sign;
                                    receipt.ecashTotalSum /= 100d * sign;
                                    for (ReceiptItem item : receipt.items) {
                                        item.price /= 100d * sign;
                                        item.sum /= 100d * sign;
                                    }
                                    s.onSuccess(receipt);
                                } else {
                                    List<ErrorAttachmentLog> attachments = new ArrayList<>();
                                    if (response.errorBody() != null) {
                                        try {
                                            attachments.add(ErrorAttachmentLog.attachmentWithText(response.errorBody().string(), "errorBody.txt"));
                                        } catch (IOException ignored) {
                                        }
                                    }
                                    CrashesHelper.logError(response.raw(), "getReceipt: null body (some part)", attachments.toArray(new ErrorAttachmentLog[0]));
                                    s.onError(new Throwable());
                                }
                            } else {
                                CrashesHelper.logError(response.raw(), "getReceipt: null body");
                                s.onError(new Throwable());
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<RootObject> call, @NonNull Throwable t) {
                            s.onError(t);
                        }
                    });
        });
    }
}
