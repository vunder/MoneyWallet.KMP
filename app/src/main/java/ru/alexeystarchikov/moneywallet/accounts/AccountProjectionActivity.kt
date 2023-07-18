package ru.alexeystarchikov.moneywallet.accounts

import android.content.Context
import android.content.Intent
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.AccountType
import java.util.UUID

@AndroidEntryPoint
class AccountProjectionActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment {
        val accountId = intent?.extras?.getUUID(EXTRA_ACCOUNT_ID) ?: emptyGuid()
        return AccountProjectionFragment().apply {
            arguments = bundleOf(EXTRA_ACCOUNT_ID to accountId.asString())
        }
    }

    companion object {
        val EXTRA_ACCOUNT_ID = AccountProjectionActivity::class.java.name + ".ACCOUNT_ID"

        fun newIntent(packageContext: Context, accountId: UUID): Intent =
            Intent(packageContext, AccountProjectionActivity::class.java).apply {
                putUUID(EXTRA_ACCOUNT_ID, accountId)
            }
    }
}
