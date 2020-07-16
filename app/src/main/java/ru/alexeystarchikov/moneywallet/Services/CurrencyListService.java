package ru.alexeystarchikov.moneywallet.Services;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.reactivex.Single;
import io.reactivex.schedulers.Schedulers;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.ResponseBody;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava2.RxJava2CallAdapterFactory;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Query;
import ru.alexeystarchikov.moneywallet.BuildConfig;
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper;

public class CurrencyListService {

    public static class CurrencyModel {
        @SerializedName("id")
        public String Code;
        @SerializedName("currencyName")
        public String Name;
        @SerializedName("currencySymbol")
        public String Suffix;
    }

    public static class RateInfo {
        public double Rate;
        String MainCode;
        public String Code;
        public Date UpdateTime;
    }

    static class CurrenciesList {
        public List<CurrencyModel> list;
    }

    interface CurrencyService {
        @GET("currencies?apiKey=" + BuildConfig.CurrenciesApiKey)
        Single<CurrenciesList> currenciesList();

        @GET("convert?apiKey=" + BuildConfig.CurrenciesApiKey)
        Single<RateInfo> currencyRate(@Query("q") String codes);
    }

    interface FreeCurrencyService {
        @GET("latest")
        Single<RateInfo> currencyRate(@Query("symbols") String codes, @Query("base") String base);
    }

    static class ListDeserializer implements JsonDeserializer<CurrenciesList> {
        @Override
        public CurrenciesList deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
            CurrenciesList result = new CurrenciesList();
            result.list = new ArrayList<>();

            JsonObject jsonObject = json.getAsJsonObject().getAsJsonObject("results");
            for (Map.Entry<String, JsonElement> entry : jsonObject.entrySet()) {
                CurrencyModel model = new CurrencyModel();
                model.Code = entry.getKey();
                JsonObject obj = entry.getValue().getAsJsonObject();
                model.Name = obj.get("currencyName").getAsString();
                if (obj.has("currencySymbol")) {
                    model.Suffix = obj.get("currencySymbol").getAsString();
                }
                result.list.add(model);
            }

            return result;
        }
    }

    static class RateDeserializer implements JsonDeserializer<RateInfo> {
        @Override
        public RateInfo deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
            JsonObject jsonObject = json.getAsJsonObject().getAsJsonObject("results");
            if (jsonObject == null || jsonObject.entrySet().isEmpty()) {
                return null;
            }
            jsonObject = jsonObject.entrySet().iterator().next().getValue().getAsJsonObject();
            RateInfo rate = new RateInfo();
            rate.Code = jsonObject.get("fr").getAsString();
            rate.MainCode = jsonObject.get("to").getAsString();
            rate.Rate = jsonObject.get("val").getAsDouble();
            rate.UpdateTime = Calendar.getInstance(Locale.getDefault()).getTime();

            return rate;
        }
    }

    static class FreeRateDeserializer implements JsonDeserializer<RateInfo> {
        @Override
        public RateInfo deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
            JsonObject jsonObject = json.getAsJsonObject().getAsJsonObject("rates");
            if (jsonObject == null || jsonObject.entrySet().isEmpty()) {
                return null;
            }
            RateInfo rate = new RateInfo();
            rate.Code = jsonObject.entrySet().iterator().next().getKey();
            rate.MainCode = json.getAsJsonObject().get("base").getAsString();
            rate.Rate = 1 / jsonObject.entrySet().iterator().next().getValue().getAsDouble();
            rate.UpdateTime = Calendar.getInstance(Locale.getDefault()).getTime();

            return rate;
        }
    }

    private CurrencyService service;
    private FreeCurrencyService freeService;

    private static final String API_BASE_URL = "https://free.currconv.com/api/v7/";

    public CurrencyListService() {
        Gson gson = new GsonBuilder()
//                .setDateFormat(DATE_FORMAT)
                .registerTypeAdapter(CurrenciesList.class, new ListDeserializer())
                .registerTypeAdapter(RateInfo.class, new RateDeserializer())
                .create();

        OkHttpClient okHttpClient = new OkHttpClient.Builder()
                .addInterceptor(chain -> {
                    Request request = chain.request();
                    okhttp3.Response response = chain.proceed(request);

                    ResponseBody body = response.body();
                    if (body == null || body.contentLength() == 0 || !response.isSuccessful()) {
                        CrashesHelper.logError(response, "CurrencyListService -> Interceptor");
                    }

                    // todo deal with the issues the way you need to
                    if (response.code() == 500) {
//                            startActivity(
//                                    new Intent(
//                                            ErrorHandlingActivity.this,
//                                            ServerIsBrokenActivity.class
//                                    )
//                            );

                        return response;
                    }

                    return response;
                })
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(API_BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .addCallAdapterFactory(RxJava2CallAdapterFactory.createWithScheduler(Schedulers.io()))
                .build();
        service = retrofit.create(CurrencyService.class);

        gson = new GsonBuilder()
//                .setDateFormat(DATE_FORMAT)
                .registerTypeAdapter(RateInfo.class, new FreeRateDeserializer())
                .create();
        retrofit = new Retrofit.Builder()
                .baseUrl("https://api.exchangeratesapi.io/")
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .addCallAdapterFactory(RxJava2CallAdapterFactory.createWithScheduler(Schedulers.io()))
                .build();
        freeService = retrofit.create(FreeCurrencyService.class);
    }

    public Single<List<CurrencyModel>> currenciesList() {
        return service.currenciesList().doOnError(e -> {
        }).map(x -> x.list);
    }

    public Single<RateInfo> getRate(String code, String mainCode) {
//        return service.currencyRate(code + "_" + mainCode).doOnError(e -> {});
        return freeService.currencyRate(code, mainCode).doOnError(e -> {});
    }

//    public Observable<RateInfo> getRates(String[] codes, String mainCode) {
//        return Observable.fromArray(codes)
//                .flatMap(code -> service.currencyRate(code + "_" + mainCode).doOnError(e -> {}).toObservable())
//                .doOnError(e -> {});
//    }

}
