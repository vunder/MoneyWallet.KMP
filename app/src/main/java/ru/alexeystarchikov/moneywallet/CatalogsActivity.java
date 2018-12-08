package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;

import androidx.fragment.app.Fragment;

public class CatalogsActivity extends SingleFragmentActivity {

    public static Intent newIntent(Context packageContext) {
        Intent intent = new Intent(packageContext, CatalogsActivity.class);
        return  intent;
    }

    @Override
    protected Fragment createFragment() {
//        int accountId = getIntent().getExtras().getInt(EXTRA_ACCOUNT_ID);
        return CatalogsFragment.newInstance();
    }

}
