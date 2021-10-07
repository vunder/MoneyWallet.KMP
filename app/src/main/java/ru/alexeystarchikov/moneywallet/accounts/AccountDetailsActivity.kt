package ru.alexeystarchikov.moneywallet.accounts

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import androidx.lifecycle.LifecycleObserver
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import java.util.*

class AccountDetailsActivity : SingleFragmentActivity(), LifecycleObserver {
    override fun createFragment(): Fragment {
        val accountId = intent?.extras?.getUUID(EXTRA_ACCOUNT_ID) ?: emptyGuid()
        return AccountDetailsFragment.newInstance(accountId)
    }

    companion object {
        val EXTRA_ACCOUNT_ID = AccountDetailsActivity::class.java.name + ".ACCOUNT_ID"

        fun newIntent(packageContext: Context, accountId: UUID): Intent {
            val intent = Intent(packageContext, AccountDetailsActivity::class.java)
            intent.putUUID(EXTRA_ACCOUNT_ID, accountId)
            return intent
        }
    }
}
