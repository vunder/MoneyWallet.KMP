package ru.alexeystarchikov.moneywallet;

import androidx.fragment.app.Fragment;

public class CurrencyListActivity extends SingleFragmentActivity {

    @Override
    protected Fragment createFragment() {
        return new CurrencyListFragment();
    }
}
