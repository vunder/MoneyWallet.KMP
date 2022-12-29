package ru.alexeystarchikov.moneywallet.accounts

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import androidx.lifecycle.LifecycleObserver
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.AccountType
import java.util.*

@AndroidEntryPoint
class AccountDetailsActivity : SingleFragmentActivity(), LifecycleObserver {
    override fun createFragment(): Fragment {
        val accountId = intent?.extras?.getUUID(EXTRA_ACCOUNT_ID) ?: emptyGuid()
        val accountType = AccountType.fromInt(intent?.extras?.getInt(EXTRA_ACCOUNT_TYPE, 0) ?: 0)
        return AccountDetailsFragment.newInstance(accountId, accountType)
    }

    companion object {
        val EXTRA_ACCOUNT_ID = AccountDetailsActivity::class.java.name + ".ACCOUNT_ID"
        val EXTRA_ACCOUNT_TYPE = AccountDetailsActivity::class.java.name + ".ACCOUNT_TYPE"

        fun newIntent(packageContext: Context, accountId: UUID, accountType: AccountType): Intent {
            val intent = Intent(packageContext, AccountDetailsActivity::class.java)
            intent.putUUID(EXTRA_ACCOUNT_ID, accountId)
            intent.putExtra(EXTRA_ACCOUNT_TYPE, accountType.value)
            return intent
        }
    }
}
