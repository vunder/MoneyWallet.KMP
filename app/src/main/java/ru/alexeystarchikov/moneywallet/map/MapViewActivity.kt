package ru.alexeystarchikov.moneywallet.map

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity

@AndroidEntryPoint
class MapViewActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment = MapViewFragment.newInstance()

    companion object {
        fun newIntent(packageContext: Context?): Intent =
            Intent(packageContext, MapViewActivity::class.java)
    }
}