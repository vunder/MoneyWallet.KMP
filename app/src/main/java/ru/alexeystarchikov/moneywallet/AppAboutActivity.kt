package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment

class AppAboutActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment {
        return AppAboutFragment.newInstance()
    }

    companion object {
        fun newIntent(packageContext: Context?): Intent {
            return Intent(packageContext, AppAboutActivity::class.java)
        }
    }
}