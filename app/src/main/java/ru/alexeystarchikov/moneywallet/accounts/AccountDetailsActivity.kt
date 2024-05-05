package ru.alexeystarchikov.moneywallet.accounts

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.fragment.app.Fragment
import androidx.lifecycle.LifecycleObserver
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.accounts.presentation.details.AccountDetailsNavigation
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.AccountType
import java.util.*

@AndroidEntryPoint
class AccountDetailsActivity : ComposableActivityBase() {
    //SingleFragmentActivity(), LifecycleObserver {
//    override fun createFragment(): Fragment {
//        val accountId = intent?.extras?.getUUID(EXTRA_ACCOUNT_ID) ?: emptyGuid()
//        val accountType = AccountType.fromInt(intent?.extras?.getInt(EXTRA_ACCOUNT_TYPE, 0) ?: 0)
//        return AccountDetailsFragment.newInstance(accountId, accountType)
//    }

    @Composable
    override fun ScreenContent() {
        val accountId = intent?.extras?.getUUID(EXTRA_ACCOUNT_ID) ?: emptyGuid()
        val accountType = AccountType.fromInt(intent?.extras?.getInt(EXTRA_ACCOUNT_TYPE, 0) ?: 0)

        val navController = rememberNavController()
        AccountDetailsNavigation(
            modifier = Modifier.fillMaxSize(),
            accountId = accountId,
            navController = navController,
            onNavigateBack = { onBackPressedDispatcher.onBackPressed() },
        )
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
