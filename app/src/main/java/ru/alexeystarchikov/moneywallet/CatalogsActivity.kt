package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CatalogsActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment = CatalogsFragment.newInstance()

    companion object {
        fun newIntent(packageContext: Context?): Intent =
            Intent(packageContext, CatalogsActivity::class.java)
    }
}
