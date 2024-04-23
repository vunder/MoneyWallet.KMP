package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCaseFactory
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import java.math.BigDecimal

class AccountUiModelFactoryImpl(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val accountDetailsFactory: AccountDetailsUseCaseFactory
) : AccountUiModelFactory {
    override suspend fun create(item: AccountWithCurrency): AccountUiModel {
        item.currency.setPreserveDecimals(preferenceAccessor.preserveDecimals)
        val hasProjection = database.accountDao.hasProjection(item.account.id).first()
        val useCase = accountDetailsFactory.get(item.account.type)
        val details = useCase(item.account, item.currency)
        return when (item.account.type) {
            AccountType.CreditCard -> {
                val creditLimit = AccountHelper.getValue(
                    item.account.additionalInfo,
                    Account.CREDIT_LIMIT_INFO,
                    BigDecimal.ZERO
                )
                val available =
                    (item.account.balance ?: BigDecimal.ZERO).subtract(creditLimit)

                AccountUiModel.CreditCardAccountUiModel(
                    id = item.account.id,
                    name = item.account.name,
                    image = item.account.image,
                    balance = AccountBalance(
                        item.account.balance ?: BigDecimal.ZERO,
                        item.currency.amountToText(item.account.balance)
                    ),
                    available = if (creditLimit != BigDecimal.ZERO)
                        AccountBalance(creditLimit, item.currency.amountToText(available))
                    else
                        AccountBalance.ZERO,
                    creditUsage = if (creditLimit != BigDecimal.ZERO)
                        available.divide(creditLimit).abs().toFloat()
                    else
                        null,
                    isOpen = item.account.isOpen,
                    hasProjection = hasProjection,
                    currencyCode = item.currency.isoCode,
                    details = details
                )
            }

            AccountType.DebitCard -> {
                val overdraft = AccountHelper.getValue(
                    item.account.additionalInfo,
                    Account.OVERDRAFT_INFO,
                    BigDecimal.ZERO
                )
                val balance = item.account.balance ?: BigDecimal.ZERO
                AccountUiModel.DebitCardAccountUiModel(
                    id = item.account.id,
                    name = item.account.name,
                    image = item.account.image,
                    balance = AccountBalance(
                        balance,
                        item.currency.amountToText(item.account.balance)
                    ),
                    available = if (overdraft != BigDecimal.ZERO)
                        AccountBalance(
                            balance.add(overdraft),
                            item.currency.amountToText(balance.add(overdraft))
                        )
                    else
                        AccountBalance.ZERO,
                    isOpen = item.account.isOpen,
                    hasProjection = hasProjection,
                    currencyCode = item.currency.isoCode,
                    details = details
                )
            }

            AccountType.Loan -> AccountUiModel.LoanAccountUiModel(
                id = item.account.id,
                name = item.account.name,
                image = item.account.image,
                balance = AccountBalance(
                    item.account.balance ?: BigDecimal.ZERO,
                    item.currency.amountToText(item.account.balance)
                ),
                isOpen = item.account.isOpen,
                hasProjection = hasProjection,
                currencyCode = item.currency.isoCode,
                details = details
            )

            else -> AccountUiModel.GenericAccountUiModel(
                id = item.account.id,
                name = item.account.name,
                type = item.account.type,
                image = item.account.image,
                balance = AccountBalance(
                    item.account.balance ?: BigDecimal.ZERO,
                    item.currency.amountToText(item.account.balance)
                ),
                isOpen = item.account.isOpen,
                hasProjection = hasProjection,
                currencyCode = item.currency.isoCode,
                details = details
            )
        }
    }
}
