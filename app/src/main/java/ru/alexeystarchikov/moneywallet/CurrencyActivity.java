package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;

import androidx.fragment.app.Fragment;

public class CurrencyActivity extends SingleFragmentActivity {

    private static final String EXTRA_CURRENCY_ID = CurrencyActivity.class.getName() + "CURRENCY_ID";

    public static Intent newIntent(Context packageContext, int currencyId) {
        Intent intent = new Intent(packageContext, CurrencyActivity.class);
        intent.putExtra(EXTRA_CURRENCY_ID, currencyId);
        return  intent;
    }

    @Override
    protected Fragment createFragment() {
        int currencyId = getIntent().getExtras() != null ?
                getIntent().getExtras().getInt(EXTRA_CURRENCY_ID) :
                0;
        return CurrencyFragment.newInstance(currencyId);
    }

}
