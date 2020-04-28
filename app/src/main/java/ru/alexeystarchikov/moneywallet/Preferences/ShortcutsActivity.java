package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity;

public class ShortcutsActivity extends SingleFragmentActivity {
    @Override
    protected Fragment createFragment() {
        return ShortcutsFragment.newInstance();
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setTitle(R.string.prefs_shortcuts);
    }
}
