package ru.alexeystarchikov.moneywallet.accounts

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.accounts.application.AccountGroupEditViewModel
import ru.alexeystarchikov.moneywallet.accounts.presentation.group.AccountGroupEditScreen
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import java.util.UUID

@AndroidEntryPoint
class AccountGroupEditActivity : ComposableActivityBase() {
    private val viewModel by viewModels<AccountGroupEditViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val groupId = intent?.extras?.getUUID(EXTRA_ACCOUNT_GROUP_ID) ?: emptyGuid()
        viewModel.setGroupId(groupId)
    }

    @Composable
    override fun ScreenContent() {
        AccountGroupEditScreen(
            viewModel = viewModel,
            onGoBack = { onBackPressedDispatcher.onBackPressed() }
        )
    }

    companion object {
        private val EXTRA_ACCOUNT_GROUP_ID =
            AccountEditActivity::class.java.name + ".ACCOUNT_GROUP_ID"

        fun newIntent(packageContext: Context?, accountGroupId: UUID = emptyGuid()): Intent {
            val intent = Intent(packageContext, AccountGroupEditActivity::class.java)
            intent.putUUID(EXTRA_ACCOUNT_GROUP_ID, accountGroupId)
            return intent
        }
    }
}
