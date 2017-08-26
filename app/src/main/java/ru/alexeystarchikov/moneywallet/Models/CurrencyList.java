package ru.alexeystarchikov.moneywallet.Models;

import android.content.Context;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Created by alexe on 23.08.2017.
 */

public final class CurrencyList {
    private static CurrencyList sCurrencyList;

    public static CurrencyList get(Context context) {
        if (sCurrencyList == null)
            sCurrencyList = new CurrencyList(context);
        return sCurrencyList;
    }

    private List<Currency> mCurrencyList;
    private Currency mMainCurrency;

    private CurrencyList(Context context) {
        mCurrencyList = new ArrayList<>();
        mMainCurrency = new Currency();
        mMainCurrency.setId(1);
        mMainCurrency.setName("Main currency");
        mMainCurrency.setISOCode("RUR");
        mMainCurrency.setMain(true);
        mMainCurrency.setDigits(2);
        mMainCurrency.setSuffix("р.");
        mCurrencyList.add(mMainCurrency);

        Set<java.util.Currency> c = java.util.Currency.getAvailableCurrencies();
        for (java.util.Currency cur: c) {
            Currency currency = new Currency();
            currency.setId(mCurrencyList.size() + 1);
            currency.setName(cur.getDisplayName());
            currency.setISOCode(cur.getCurrencyCode());
            currency.setDigits(cur.getDefaultFractionDigits());
            currency.setSuffix(cur.getSymbol());
            add(currency);
        }

//        for (int i = 0; i < 100; ++i) {
//            Currency currency = new Currency();
//            currency.setName("Currency #" + i);
//            currency.setISOCode(Integer.toString(i + 1));
//            add(currency);
//        }
        //mMainCurrency = null;
    }

    public List<Currency> getItems() {
        return mCurrencyList;
    }

    public void add(@NonNull Currency currency) {
        if (mMainCurrency == null) {
            //Looking up for main currency
            if (currency.isMain()) {
                mMainCurrency = currency;
            } else {
                for (int i = 0; i < mCurrencyList.size(); ++i) {
                    if (mCurrencyList.get(i).isMain()) {
                        mMainCurrency = mCurrencyList.get(i);
                        break;
                    }
                }
            }
        } else if (currency.isMain()) {
            //You cannot add main currency in case we already have it
        } else {
            mCurrencyList.add(currency);
        }
    }

    @Nullable
    public Currency get(int id) {
        for (int i = 0; i < mCurrencyList.size(); ++i) {
            if (mCurrencyList.get(i).getId() == id)
                return mCurrencyList.get(i);
        }
        return null;
    }
}
