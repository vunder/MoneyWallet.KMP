package ru.alexeystarchikov.moneywallet.preferences

import android.os.Bundle
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity

@AndroidEntryPoint
class ShortcutsActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment =
        ShortcutsFragment.newInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.prefs_shortcuts)
    }
}
