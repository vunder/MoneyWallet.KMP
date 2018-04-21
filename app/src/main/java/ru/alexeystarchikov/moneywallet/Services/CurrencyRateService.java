package ru.alexeystarchikov.moneywallet.Services;

import java.util.Date;

import io.reactivex.Observable;
import io.reactivex.Single;

public class CurrencyRateService {

    public class CurrencyRateModel {
        public double Rate;
        public String MainCode;
        public String Code;
        public Date UpdateTime;
    }

    public static Observable<CurrencyRateModel> currencyRate(String[] codes, String mainCode) {
        return Observable.empty();
    }

    public static Single<CurrencyRateModel> currencyRate(String code, String mainCode) {
        return Single.never();
    }

}
