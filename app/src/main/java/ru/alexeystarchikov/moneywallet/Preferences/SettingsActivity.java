package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.preference.PreferenceFragmentCompat;

import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity;

public class SettingsActivity extends SingleFragmentActivity
        implements PreferenceFragmentCompat.OnPreferenceStartFragmentCallback {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    @Override
    protected Fragment createFragment() {
        return new SettingsFragment();
    }

    @Override
    public boolean onPreferenceStartFragment(PreferenceFragmentCompat caller, androidx.preference.Preference pref) {
        // Instantiate the new Fragment
        final Bundle args = pref.getExtras();
        final Fragment fragment = getSupportFragmentManager().getFragmentFactory().instantiate(
                getClassLoader(),
                pref.getFragment());
        fragment.setArguments(args);
        fragment.setTargetFragment(caller, 0);
        // Replace the existing Fragment with the new Fragment
        getSupportFragmentManager().beginTransaction()
                .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
        if (fragment instanceof ApplicationPreferenceFragment) {
            setTitle(R.string.prefs_application);
        } else if (fragment instanceof TransactionsPreferenceFragment) {
            setTitle(R.string.prefs_transactions);
        } else if (fragment instanceof DatabasePreferenceFragment) {
            setTitle(R.string.prefs_database);
        } else if (fragment instanceof SynchronizationPreferenceFragment) {
            setTitle(R.string.prefs_synchronization);
        } else if (fragment instanceof AnalyticsPreferenceFragment) {
            setTitle(R.string.prefs_app_analytics);
        } else {
            setTitle(R.string.prefs_activity_title);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
