package ru.alexeystarchikov.moneywallet.preferences

import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceFragmentCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

abstract class PreferenceFragmentBase : PreferenceFragmentCompat() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val extras = activity?.intent?.extras
        if (extras?.containsKey("scrollTo") == true) {
            val destination = extras.getString("scrollTo", "")
            // Removing navigation key
            activity?.intent?.removeExtra("scrollTo")
            lifecycleScope.launch {
                delay(200)
                scrollToPreference(destination)
            }
        }
    }
}
