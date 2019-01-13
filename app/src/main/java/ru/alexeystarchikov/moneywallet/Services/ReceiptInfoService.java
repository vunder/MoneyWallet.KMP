package ru.alexeystarchikov.moneywallet.Services;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import io.reactivex.Single;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.Path;
import retrofit2.http.Query;

public class ReceiptInfoService {

    public class UserInfo {
        public String email;
        public String name;
    }

    public class Receipt {
        public Date date;
        public int totalSum;
        public int cashTotalSum;
        public int ecashTotalSum;
        public List<ReceiptItem> items;
    }

    public class ReceiptItem {
        public String name;
        public int sum;
        public int quantity;
        public int price;
    }

    public interface FNSApi {
        @GET("/v1/mobile/users/login")
        @Headers({"Authorization: Basic Kzc5MDUyNzY4MzEwOjY1ODI3MA=="})
        Call<UserInfo> login();

        @GET("/v1/ofds/*/inns/*/fss/{fn}/operations/{receiptType}/tickets/{fd}")
        Call<Void> checkReceipt(@Path("fn") String fn, @Path("fd") String fd, @Path("receiptType") int receiptType, @Query("fiscalSign") String fpd, @Query("date") String date, @Query("sum") String amount);

        @GET("/v1/inns/*/kkts/*/fss/{fn}/tickets/{fd}?sendToEmail=no")
        @Headers({"Authorization: Basic Kzc5MDUyNzY4MzEwOjY1ODI3MA==", "Device-Id: ", "Device-OS: "})
        Call<Receipt> getReceipt(@Path("fn") String fn, @Path("fd") String fd, @Query("fiscalSign") String fpd);
    }

    private static final String BASE_URL = "https://proverkacheka.nalog.ru:9999/";
    private static final String DATE_FORMAT = "yyyy-MM-dd'T'HH:mm";

    private FNSApi mApi;

    public ReceiptInfoService() {
        Gson gson = new GsonBuilder()
                .setDateFormat(DATE_FORMAT)
                .create();
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build();
        mApi = retrofit.create(FNSApi.class);
    }

    public Single<Boolean> login() {
        return Single.create(s -> {
           mApi.login().enqueue(new Callback<UserInfo>() {
               @Override
               public void onResponse(Call<UserInfo> call, Response<UserInfo> response) {
                   s.onSuccess(response.body() != null && response.body().email.equals("vunder@bk.ru"));
               }

               @Override
               public void onFailure(Call<UserInfo> call, Throwable t) {
                   s.onError(t);
               }
           });
        });
    }

    public Single<Boolean> checkReceipt(String fn, String fd, String fpd, int receiptType, Date date, double amount) {
        String dateString = new SimpleDateFormat(DATE_FORMAT, new Locale("ru", "ru")).format(date);
        String amountString = Integer.toString((int)Math.ceil(amount * 100));
        return Single.create(s -> {
           mApi.checkReceipt(fn, fd, receiptType, fpd, dateString, amountString)
                   .enqueue(new Callback<Void>() {
                       @Override
                       public void onResponse(Call<Void> call, Response<Void> response) {
                           s.onSuccess(response.code() == 204);
                       }

                       @Override
                       public void onFailure(Call<Void> call, Throwable t) {
                           s.onError(t);
                       }
                   });
        });
    }

    public Single<Receipt> getReceipt(String fn, String fd, String fpd) {
        return Single.create(s -> {
            mApi.getReceipt(fn, fd, fpd)
                    .enqueue(new Callback<Receipt>() {
                        @Override
                        public void onResponse(Call<Receipt> call, Response<Receipt> response) {
                            s.onSuccess(response.body());
                        }

                        @Override
                        public void onFailure(Call<Receipt> call, Throwable t) {
                            s.onError(t);
                        }
                    });
        });
    }
}
