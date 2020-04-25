package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class TransactionImagesActivity extends SingleFragmentActivity {
    public static Intent newIntent(Context packageContext) {
        return new Intent(packageContext, TransactionImagesActivity.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setTitle(R.string.transaction_editor_images);
    }

    @Override
    protected Fragment createFragment() {
        return TransactionImagesFragment.newInstance();
    }
}
