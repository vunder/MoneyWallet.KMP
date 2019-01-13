package ru.alexeystarchikov.moneywallet.Services;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import io.reactivex.Single;
import okhttp3.Credentials;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Path;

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
        Call<UserInfo> login(@Header("Authorization") String credentials);

        @GET("/v1/ofds/*/inns/*/fss/{fn}/operations/{receiptType}/tickets/{fd}?fiscalSign={fpd}&date={date}&sum={amount}")
        Call<Void> checkReceipt(@Header("Authorization") String credentials, @Path("fn") String fn, @Path("fd") String fd, @Path("fpd") String fpd, @Path("receiptType") String receiptType, @Path("date") String date, @Path("amount") String amount);

        @GET("/v1/inns/*/kkts/*/fss/{fn}/tickets/{fd}?fiscalSign={fpd}&sendToEmail=no")
        Call<Receipt> getReceipt(@Header("Authorization") String credentials, @Path("fn") String fn, @Path("fd") String fd, @Path("fpd") String fpd);
    }

    private static final String BASE_URL = "https://proverkacheka.nalog.ru:9999/";

    private String mCredentials;
    private FNSApi mApi;

    public ReceiptInfoService(String name, String password) {
        mCredentials = Credentials.basic(name, password);
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .build();
        mApi = retrofit.create(FNSApi.class);
    }

    Single<Boolean> login() {
        return Single.create<Boolean>(s -> {
           mApi.login(mCredentials).enqueue(new Callback<UserInfo>() {
               @Override
               public void onResponse(Call<UserInfo> call, Response<UserInfo> response) {
                   s.onSuccess(response.body().name.equals("vunder@bk.ru"));
               }

               @Override
               public void onFailure(Call<UserInfo> call, Throwable t) {
                   s.onError(t);
               }
           });
        });
    }

    Single<Boolean> checkReceipt(String fn, String fd, String fpd, int receiptType, Date date, double amount) {
        String dateString = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:00", Locale.getDefault()).format(date);
        String amountString = Double.toString(Double.round(amount * 10, 2));
        return Single.create(s -> {
           mApi.checkReceipt(mCredentials, fn, fd, fpd, Integer.toString(receiptType), dateString, amountString)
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

    Single<Receipt> getReceipt(String fn, String fd, String fpd) {
        String dateString = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:00", Locale.getDefault()).format(date);
        return Single.create(s -> {
            mApi.getReceipt(mCredentials, fn, fd, fpd)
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
