package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;

import androidx.fragment.app.Fragment;

public class TransactionImagesActivity extends SingleFragmentActivity {
    public static Intent newIntent(Context packageContext) {
        Intent intent = new Intent(packageContext, TransactionImagesActivity.class);
        return  intent;
    }

    @Override
    protected Fragment createFragment() {
        return TransactionImagesFragment.newInstance();
    }
}
