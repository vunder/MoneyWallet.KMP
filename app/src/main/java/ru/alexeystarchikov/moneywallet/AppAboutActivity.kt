package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AppAboutActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment {
        return AppAboutFragment.newInstance()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)

        (supportFragmentManager.findFragmentById(R.id.fragment_container) as? AppAboutFragment)
            ?.onNewIntent(intent)
    }

    companion object {
        fun newIntent(packageContext: Context?): Intent {
            return Intent(packageContext, AppAboutActivity::class.java)
        }
    }
}
