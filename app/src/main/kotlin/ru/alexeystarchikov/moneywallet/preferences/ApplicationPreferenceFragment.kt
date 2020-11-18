package ru.alexeystarchikov.moneywallet.preferences

import android.os.Bundle
import androidx.preference.PreferenceFragmentCompat
import ru.alexeystarchikov.moneywallet.R

class ApplicationPreferenceFragment : PreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences_application, rootKey)
    }
}
