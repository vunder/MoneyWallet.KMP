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

import io.reactivex.Observable;
import io.reactivex.Single;
import io.reactivex.schedulers.Schedulers;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava2.RxJava2CallAdapterFactory;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Query;

public class CurrencyListService {

    public class CurrencyModel {
        @SerializedName("id")
        public String Code;
        @SerializedName("currencyName")
        public String Name;
        @SerializedName("currencySymbol")
        public String Suffix;
    }

    public class RateInfo {
        public double Rate;
        public String MainCode;
        public String Code;
        public Date UpdateTime;
    }

    class CurrenciesList {
        public List<CurrencyModel> list;
    }

    interface CurrencyService {
        @GET("currencies?apiKey=28d3923e4de9c7d37906")
        Single<CurrenciesList> currenciesList();
        @GET("convert?apiKey=28d3923e4de9c7d37906")
        Single<RateInfo> currencyRate(@Query("q") String codes);
    }

    class ListDeserializer implements JsonDeserializer<CurrenciesList> {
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
            }

            return result;
        }
    }

    class RateDeserializer implements JsonDeserializer<RateInfo> {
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

    private CurrencyService service;

    private static final String API_BASE_URL = "https://free.currencyconverterapi.com/api/v6/";

    public CurrencyListService() {
        Gson gson = new GsonBuilder()
//                .setDateFormat(DATE_FORMAT)
                .registerTypeAdapter(CurrenciesList.class, new ListDeserializer())
                .registerTypeAdapter(RateInfo.class, new RateDeserializer())
                .create();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(API_BASE_URL)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .addCallAdapterFactory(RxJava2CallAdapterFactory.createWithScheduler(Schedulers.io()))
                .build();
        service = retrofit.create(CurrencyService.class);
    }

    public Single<List<CurrencyModel>> currenciesList() {
        return service.currenciesList().map(x -> x.list);
    }

    public Single<RateInfo> getRate(String code, String mainCode) {
        return service.currencyRate(code + "_" + mainCode)
                .flatMap(x -> {
                    if (x == null) {
                        return Single.never();
                    }
                    return Single.error(new RateNotFoundException());
                });
    }

    public Observable<RateInfo> getRates(String[] codes, String mainCode) {
        return Observable.fromArray(codes)
                .flatMap(code -> service.currencyRate(code + "_" + mainCode).toObservable());
    }

}
