package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.AccountType
import java.util.UUID

@Immutable
sealed interface AccountUiModel {
    val id: UUID
    val name: String
    val type: AccountType
    val image: ByteArray?
    val balance: AccountBalance
    val isOpen: Boolean
    val hasProjection: Boolean
    val hasInterest: Boolean
    val currencyCode: String
    val details: List<Pair<String, String>>

    class GenericAccountUiModel(
        override val id: UUID,
        override val name: String,
        override val type: AccountType,
        override val image: ByteArray? = null,
        override val balance: AccountBalance,
        override val isOpen: Boolean = true,
        override val hasProjection: Boolean = false,
        override val hasInterest: Boolean = false,
        override val currencyCode: String = "",
        override val details: List<Pair<String, String>> = emptyList()
    ) : AccountUiModel

    class CreditCardAccountUiModel(
        override val id: UUID,
        override val name: String,
        override val image: ByteArray? = null,
        override val balance: AccountBalance,
        override val isOpen: Boolean = true,
        override val hasProjection: Boolean = false,
        override val hasInterest: Boolean = false,
        override val currencyCode: String = "",
        override val details: List<Pair<String, String>> = emptyList(),
        val available: AccountBalance = AccountBalance.ZERO,
        val creditUsage: Float? = null
    ) : AccountUiModel {
        override val type = AccountType.CreditCard
    }

    class DebitCardAccountUiModel(
        override val id: UUID,
        override val name: String,
        override val image: ByteArray? = null,
        override val balance: AccountBalance,
        override val isOpen: Boolean = true,
        override val hasProjection: Boolean = false,
        override val hasInterest: Boolean = false,
        override val currencyCode: String = "",
        override val details: List<Pair<String, String>> = emptyList(),
        val available: AccountBalance = AccountBalance.ZERO
    ) : AccountUiModel {
        override val type = AccountType.DebitCard
    }

    class LoanAccountUiModel(
        override val id: UUID,
        override val name: String,
        override val image: ByteArray? = null,
        override val balance: AccountBalance,
        override val isOpen: Boolean = true,
        override val hasProjection: Boolean = false,
        override val hasInterest: Boolean = false,
        override val currencyCode: String = "",
        override val details: List<Pair<String, String>> = emptyList(),
        /**
         * false - you owe
         * true - owes you
         * null - OK
         */
        val owe: Boolean? = null
    ) : AccountUiModel {
        override val type = AccountType.Loan
    }

    data object EMPTY : AccountUiModel {
        override val id: UUID = emptyGuid()
        override val name: String = ""
        override val type: AccountType = AccountType.Cash
        override val image: ByteArray? = null
        override val balance: AccountBalance = AccountBalance.ZERO
        override val hasInterest: Boolean = false
        override val isOpen: Boolean = true
        override val hasProjection: Boolean = false
        override val currencyCode: String = ""
        override val details: List<Pair<String, String>> = emptyList()
    }
}
