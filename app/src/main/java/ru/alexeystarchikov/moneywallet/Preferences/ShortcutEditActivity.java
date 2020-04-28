package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity;

public class ShortcutEditActivity extends SingleFragmentActivity {
    @Override
    protected Fragment createFragment() {
        return ShortcutEditFragment.newInstance();
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setTitle(ShortcutsHelper.hasData(getIntent().getExtras())
                ? R.string.prefs_shortcuts_edit
                : R.string.prefs_shortcuts_create
        );
    }
}
