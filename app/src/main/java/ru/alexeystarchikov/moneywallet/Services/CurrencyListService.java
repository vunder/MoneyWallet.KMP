package ru.alexeystarchikov.moneywallet.Services;

import org.simpleframework.xml.Element;
import org.simpleframework.xml.ElementList;
import org.simpleframework.xml.Path;
import org.simpleframework.xml.Root;
import org.simpleframework.xml.convert.AnnotationStrategy;
import org.simpleframework.xml.core.Persister;

import java.util.List;

import io.reactivex.Single;
import io.reactivex.schedulers.Schedulers;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava2.RxJava2CallAdapterFactory;
import retrofit2.converter.simplexml.SimpleXmlConverterFactory;
import retrofit2.http.GET;

public class CurrencyListService {

    @Root(name = "CcyNtry", strict = false)
    public class CurrencyModel {
        public CurrencyModel(){}

        @Element(name = "CtryNm")
        public String Name;
        @Element(name = "Ccy")
        public String Code;
        @Element(name = "CcyMnrUnts")
        public int Units;
    }

    @Root(name = "ISO_4217", strict = false)
    public class CurrencyTable {
        public CurrencyTable(){}

        @ElementList(name="CcyNtry", inline=true)
        @Path("CcyTbl")
        public List<CurrencyModel> currencyModelList;
    }

    public interface CurrencyService {
        @GET("lists/list_one.xml")
        Single<List<CurrencyModel>> currenciesList();
        @GET("lists/list_one.xml")
        Single<CurrencyTable> currenciesTable();
    }

    private CurrencyService service;

    private static final String API_BASE_URL = "http://www.currency-iso.org/dam/downloads/";
    private static final String URL = "http://www.currency-iso.org/dam/downloads/lists/list_one.xml";

    public CurrencyListService() {
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(API_BASE_URL)
                .client(new OkHttpClient.Builder().addInterceptor(new HttpLoggingInterceptor()).build())
                .addConverterFactory(SimpleXmlConverterFactory.createNonStrict(new Persister(new AnnotationStrategy())))
                .addCallAdapterFactory(RxJava2CallAdapterFactory.createWithScheduler(Schedulers.io()))
                .build();
        service = retrofit.create(CurrencyService.class);
    }

    public Single<CurrencyTable> currenciesList() {
        return service.currenciesTable();
    }

}
