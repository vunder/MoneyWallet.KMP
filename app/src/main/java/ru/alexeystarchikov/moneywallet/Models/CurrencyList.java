package ru.alexeystarchikov.moneywallet.Models;

import android.support.annotation.NonNull;
import android.support.annotation.Nullable;

import java.util.ArrayList;

/**
 * Created by alexe on 23.08.2017.
 */

public final class CurrencyList {
    private static CurrencyList mInstance;

    public static CurrencyList getInstance() {
        if (mInstance == null)
            mInstance = new CurrencyList();
        return mInstance;
    }

    private ArrayList<Currency> mCurrencyList;
    private Currency mMainCurrency;

    private CurrencyList() {
        mCurrencyList = new ArrayList<>();
        mMainCurrency = null;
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
        }
        mCurrencyList.add(currency);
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
