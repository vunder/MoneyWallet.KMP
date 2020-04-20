package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class CurrencyListActivity extends SingleFragmentActivity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle(R.string.title_activity_currencies);
    }

    @Override
    protected Fragment createFragment() {
        return new CurrencyListFragment();
    }
}
