package ru.alexeystarchikov.moneywallet.preferences

import android.os.Bundle
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity

@AndroidEntryPoint
class ShortcutEditActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment =
        ShortcutEditFragment.newInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(
            if (ShortcutsHelper.hasData(intent.extras)) R.string.prefs_shortcuts_edit else R.string.prefs_shortcuts_create
        )
    }
}
