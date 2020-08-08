package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment

class CatalogsActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment? {
//        int accountId = getIntent().getExtras().getInt(EXTRA_ACCOUNT_ID);
        return CatalogsFragment.newInstance()
    }

    companion object {
        fun newIntent(packageContext: Context?): Intent {
            return Intent(packageContext, CatalogsActivity::class.java)
        }
    }
}