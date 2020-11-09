package ru.alexeystarchikov.moneywallet.accounts

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity

class AccountEditActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment {
        val accountId = if (intent.extras != null) intent.extras!!.getInt(EXTRA_ACCOUNT_ID) else 0
        return AccountEditFragment.newInstance(accountId)
    }

    companion object {
        private val EXTRA_ACCOUNT_ID = AccountEditActivity::class.java.name + ".ACCOUNT_ID"

        @JvmOverloads
        fun newIntent(packageContext: Context?, accountId: Int = 0): Intent {
            val intent = Intent(packageContext, AccountEditActivity::class.java)
            intent.putExtra(EXTRA_ACCOUNT_ID, accountId)
            return intent
        }
    }
}
