package ru.alexeystarchikov.moneywallet.Preferences

import android.os.Bundle
import androidx.preference.PreferenceFragmentCompat
import ru.alexeystarchikov.moneywallet.R

class ConfirmationsPreferenceFragment : PreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences_confirmations, rootKey)
    }
}
