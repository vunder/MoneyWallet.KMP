package ru.alexeystarchikov.moneywallet.accounts

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import androidx.lifecycle.LifecycleObserver
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity

class AccountDetailsActivity : SingleFragmentActivity(), LifecycleObserver {
    override fun createFragment(): Fragment {
        val accountId = if (intent.extras != null) intent.extras!!.getInt(EXTRA_ACCOUNT_ID) else 0
        return AccountDetailsFragment.newInstance(accountId)
    }

    companion object {
        val EXTRA_ACCOUNT_ID = AccountDetailsActivity::class.java.name + ".ACCOUNT_ID"
        fun newIntent(packageContext: Context?, currencyId: Int): Intent {
            val intent = Intent(packageContext, AccountDetailsActivity::class.java)
            intent.putExtra(EXTRA_ACCOUNT_ID, currencyId)
            return intent
        }
    }
}
