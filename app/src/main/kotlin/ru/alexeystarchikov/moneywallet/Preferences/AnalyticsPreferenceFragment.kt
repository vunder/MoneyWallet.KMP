package ru.alexeystarchikov.moneywallet.Preferences

import android.os.Bundle
import androidx.preference.PreferenceFragmentCompat
import ru.alexeystarchikov.moneywallet.R

class AnalyticsPreferenceFragment : PreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences_analytics, rootKey)
    }
}
