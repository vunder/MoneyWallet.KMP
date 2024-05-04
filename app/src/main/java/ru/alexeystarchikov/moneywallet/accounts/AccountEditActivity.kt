package ru.alexeystarchikov.moneywallet.accounts

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.AccountType
import java.util.*

@AndroidEntryPoint
class AccountEditActivity : ComposableActivityBase() {
    override fun onSettingContent(savedInstanceState: Bundle?) {
        super.onSettingContent(savedInstanceState)

        val accountId = intent?.extras?.getUUID(EXTRA_ACCOUNT_ID) ?: emptyGuid()
        val accountType = AccountType.fromInt(intent?.extras?.getInt(EXTRA_ACCOUNT_TYPE) ?: 0)
    }

    @Composable
    override fun ScreenContent() {
        TODO("Not yet implemented")
    }
    companion object {
        private val EXTRA_ACCOUNT_ID = AccountEditActivity::class.java.name + ".ACCOUNT_ID"
        private val EXTRA_ACCOUNT_TYPE = AccountEditActivity::class.java.name + ".ACCOUNT_TYPE"

        fun newIntent(
            packageContext: Context?,
            accountId: UUID = emptyGuid(),
            type: AccountType = AccountType.Cash
        ): Intent {
            val intent = Intent(packageContext, AccountEditActivity::class.java)
            intent.putUUID(EXTRA_ACCOUNT_ID, accountId)
            intent.putExtra(EXTRA_ACCOUNT_TYPE, type.value)
            return intent
        }
    }
}
