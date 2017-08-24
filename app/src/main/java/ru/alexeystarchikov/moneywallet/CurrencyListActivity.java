package ru.alexeystarchikov.moneywallet;

import android.support.v4.app.Fragment;
import android.support.v7.app.AppCompatActivity;
import android.os.Bundle;
import android.support.v7.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Currency;

public class CurrencyListActivity extends SingleFragmentActivity {

    @Override
    protected Fragment createFragment() {
        return new CurrencyListFragment();
    }
}
