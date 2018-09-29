package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;

import androidx.fragment.app.Fragment;

public class AppAboutActivity extends SingleFragmentActivity {

    public static Intent newIntent(Context packageContext) {
        return new Intent(packageContext, AppAboutActivity.class);
    }

    @Override
    protected Fragment createFragment() {
        return AppAboutFragment.newInstance();
    }

}
