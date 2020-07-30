package ru.alexeystarchikov.moneywallet.Services;

import android.util.Log;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.Expose;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import io.reactivex.Single;
import io.reactivex.schedulers.Schedulers;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava2.RxJava2CallAdapterFactory;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.Path;
import retrofit2.http.Query;
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper;

public class ReceiptInfoService {

    private static final String TAG = ReceiptInfoService.class.getSimpleName();

    public static class UserInfo {
        String email;
        public String name;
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

    public static class RootObject {
        Document document;
    }

    public static class Document {
        Receipt receipt;
    }

    public interface FNSApi {
        @GET("/v1/mobile/users/login")
        @Headers({"Authorization: Basic Kzc5MDUyNzY4MzEwOjY1ODI3MA=="})
        Call<UserInfo> login();

        @GET("/v1/ofds/*/inns/*/fss/{fn}/operations/{receiptType}/tickets/{fd}")
        Call<Void> checkReceipt(@Path("fn") String fn, @Path("fd") String fd, @Path("receiptType") int receiptType, @Query("fiscalSign") String fpd, @Query(value = "date", encoded = true) String date, @Query("sum") String amount);

        @GET("/v1/inns/*/kkts/*/fss/{fn}/tickets/{fd}?sendToEmail=no")
        @Headers({"Authorization: Basic Kzc5MDUyNzY4MzEwOjY1ODI3MA==", "Device-Id: ", "Device-OS: "})
        Call<RootObject> getReceipt(@Path("fn") String fn, @Path("fd") String fd, @Query("fiscalSign") String fpd);
    }

    private static final String BASE_URL = "https://proverkacheka.nalog.ru:9999/";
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

                    ResponseBody body = response.body();
                    if (body == null || body.contentLength() == 0 || !response.isSuccessful()) {
                        CrashesHelper.logError(response, "ReceiptInfoService -> Interceptor");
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

    public Single<Boolean> login() {
        return Single.create(s -> mApi.login().enqueue(new Callback<UserInfo>() {
            @Override
            public void onResponse(@NonNull Call<UserInfo> call, @NonNull Response<UserInfo> response) {
                s.onSuccess(response.body() != null && response.body().email.equals("vunder@bk.ru"));
            }

            @Override
            public void onFailure(@NonNull Call<UserInfo> call, @NonNull Throwable t) {
                s.onError(t);
            }
        }));
    }

    public Single<Boolean> checkReceipt(String fn, String fd, String fpd, int receiptType, Date date, double amount) {
        String dateString = new SimpleDateFormat(DATE_FORMAT, new Locale("ru", "ru")).format(date);
        String amountString = Integer.toString((int)Math.ceil(amount * 100));
        return Single.create(s -> mApi.checkReceipt(fn, fd, receiptType, fpd, dateString, amountString)
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                        s.onSuccess(response.code() == 204);
                    }

                    @Override
                    public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                        s.onError(t);
                    }
                }));
    }

    public Single<Receipt> getReceipt(String fn, String fd, String fpd) {
        return Single.create(s -> {
            Log.d(TAG, "sending getReceipt request");
            mApi.getReceipt(fn, fd, fpd)
                    .enqueue(new Callback<RootObject>() {
                        @Override
                        public void onResponse(@NonNull Call<RootObject> call, @NonNull Response<RootObject> response) {
                            if (response.body() != null) {
                                Receipt receipt = response.body().document.receipt;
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
