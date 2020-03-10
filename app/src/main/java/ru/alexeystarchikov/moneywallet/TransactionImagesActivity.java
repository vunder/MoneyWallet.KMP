package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;

import androidx.fragment.app.Fragment;

public class TransactionImagesActivity extends SingleFragmentActivity {
    public static Intent newIntent(Context packageContext) {
        return new Intent(packageContext, TransactionImagesActivity.class);
    }

    @Override
    protected Fragment createFragment() {
        return TransactionImagesFragment.newInstance();
    }
}
