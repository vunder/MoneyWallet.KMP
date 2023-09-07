package ru.alexeystarchikov.moneywallet.accounts.groups

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.accounts.AccountEditActivity
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import java.util.*

@AndroidEntryPoint
class AccountGroupEditActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment {
        val accountId = intent?.extras?.getUUID(EXTRA_ACCOUNT_GROUP_ID) ?: emptyGuid()
        return AccountGroupEditFragment.newInstance(accountId)
    }

    companion object {
        private val EXTRA_ACCOUNT_GROUP_ID = AccountEditActivity::class.java.name + ".ACCOUNT_GROUP_ID"

        fun newIntent(packageContext: Context?, accountGroupId: UUID = emptyGuid()): Intent {
            val intent = Intent(packageContext, AccountGroupEditActivity::class.java)
            intent.putUUID(EXTRA_ACCOUNT_GROUP_ID, accountGroupId)
            return intent
        }
    }
}
