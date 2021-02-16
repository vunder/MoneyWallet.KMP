package ru.alexeystarchikov.moneywallet.preferences

import android.os.Bundle
import androidx.preference.PreferenceFragmentCompat
import ru.alexeystarchikov.moneywallet.R

class SynchronizationPreferenceFragment : PreferenceFragmentCompat() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences_synchronization, rootKey)
    }
}
