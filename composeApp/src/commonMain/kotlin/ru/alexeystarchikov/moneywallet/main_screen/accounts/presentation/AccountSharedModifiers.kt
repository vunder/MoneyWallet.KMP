package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.alexeystarchikov.moneywallet.navigation.sharedNavBounds
import kotlin.uuid.Uuid

/** Account elements animated from the accounts list to account details */
private enum class AccountSharedElement { Name, Icon, Balance }

/** Shared element key of an account element, animated from the accounts list to account details */
private data class AccountSharedKey(val accountId: Uuid, val element: AccountSharedElement)

/** Modifiers of the account name, icon and balance, animated between the accounts list and account details */
class AccountSharedModifiers(
    val name: Modifier = Modifier,
    val icon: Modifier = Modifier,
    val balance: Modifier = Modifier
) {
    companion object {
        val None = AccountSharedModifiers()
    }
}

/** Animates the name, icon and balance of the account [accountId] between the accounts list and account details */
@Composable
fun accountSharedModifiers(accountId: Uuid) = AccountSharedModifiers(
    name = Modifier.sharedNavBounds(AccountSharedKey(accountId, AccountSharedElement.Name)),
    icon = Modifier.sharedNavBounds(AccountSharedKey(accountId, AccountSharedElement.Icon)),
    balance = Modifier.sharedNavBounds(AccountSharedKey(accountId, AccountSharedElement.Balance))
)
