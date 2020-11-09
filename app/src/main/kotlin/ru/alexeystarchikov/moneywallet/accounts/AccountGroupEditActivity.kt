package ru.alexeystarchikov.moneywallet.accounts

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity

class AccountGroupEditActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment {
        val accountId = if (intent.extras != null) intent.extras!!.getInt(EXTRA_ACCOUNT_GROUP_ID) else 0
        return AccountGroupEditFragment.newInstance(accountId)
    }

    companion object {
        private val EXTRA_ACCOUNT_GROUP_ID = AccountEditActivity::class.java.name + ".ACCOUNT_GROUP_ID"

        @JvmOverloads
        fun newIntent(packageContext: Context?, accountGroupId: Int = 0): Intent {
            val intent = Intent(packageContext, AccountGroupEditActivity::class.java)
            intent.putExtra(EXTRA_ACCOUNT_GROUP_ID, accountGroupId)
            return intent
        }
    }
}
