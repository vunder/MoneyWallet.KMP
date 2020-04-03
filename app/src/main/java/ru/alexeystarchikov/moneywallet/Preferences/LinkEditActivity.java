package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import ru.alexeystarchikov.moneywallet.SingleFragmentActivity;

public class LinkEditActivity extends SingleFragmentActivity {
    @Override
    protected Fragment createFragment() {
        return LinkEditFragment.newInstance();
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setTitle("Create/Edit link");
    }
}
