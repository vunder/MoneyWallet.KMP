package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import ru.alexeystarchikov.moneywallet.accounts.domain.InterestTiers
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.convertToString
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.extensions.roundBy
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountDetailsUseCaseFactory
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.math.abs

class AccountUiModelFactoryImpl(
    private val database: IMoneyWalletDatabase,
    private val accountDetailsFactory: AccountDetailsUseCaseFactory,
    private val platform: Platform,
    private val transactionPreferences: TransactionPreferenceAccessor,
    private val crashLogger: CrashLogger
) : AccountUiModelFactory {
    override suspend fun create(account: Account, currency: Currency): AccountUiModel {
        val hasProjection = database.accountDao.hasProjection(account.id).first()
        val hasInterest =
            account.type == AccountType.BankAccount && InterestTiers.fromAdditionalInfo(account.additionalInfo).hasInterest
        val useCase = accountDetailsFactory.get(account.type)
        val details = useCase(account, currency)
        val balance = account.balance ?: BigDecimal.zero()
        val preserveDecimals = transactionPreferences.preserveDecimalsFlow.first()

        return when (account.type) {
            AccountType.CreditCard -> {
                val creditLimit = AccountHelper.getValue(
                    account.additionalInfo,
                    Account.CREDIT_LIMIT_INFO,
                    BigDecimal.zero()
                )
                val hasCreditLimit = creditLimit.abs().toDouble() > 1e-6
                val available =
                    (account.balance ?: BigDecimal.zero()).subtract(creditLimit)

                AccountUiModel.CreditCardAccountUiModel(
                    id = account.id,
                    name = account.name,
                    image = account.image,
                    balance = AccountBalance(
                        account.balance ?: BigDecimal.zero(),
                        account.balance.formatWith(platform, currency, preserveDecimals)
                    ),
                    available = if (hasCreditLimit)
                        AccountBalance(
                            available,
                            available.formatWith(platform, currency, preserveDecimals)
                        )
                    else
                        AccountBalance.ZERO,
                    creditUsage = if (hasCreditLimit)
                        try {
                            available
                                .divide(creditLimit, BigDecimalTypeConverter.DECIMAL_MODE)
                                .roundBy(currency.digits)
                                .abs()
                                .toFloat()
                        } catch (ex: Throwable) {
                            crashLogger.logError(
                                ex,
                                "AccountUiModelFactoryImpl.CreditCard",
                                mutableMapOf(
                                    "info" to (account.additionalInfo ?: ""),
                                    "currency.digits" to currency.digits.toString(),
                                    "account.balance" to (account.balance?.convertToString() ?: "")
                                )
                            )
                            null
                        }
                    else
                        null,
                    isOpen = account.isOpen,
                    hasProjection = hasProjection,
                    hasInterest = hasInterest,
                    currencyCode = currency.isoCode,
                    details = details
                )
            }

            AccountType.DebitCard -> {
                val overdraft = AccountHelper.getValue(
                    account.additionalInfo,
                    Account.OVERDRAFT_INFO,
                    BigDecimal.ZERO
                )
                val hasOverdraft = overdraft.abs().toDouble() > 1e-6
                val available = balance.add(overdraft)
                AccountUiModel.DebitCardAccountUiModel(
                    id = account.id,
                    name = account.name,
                    image = account.image,
                    balance = AccountBalance(
                        balance,
                        account.balance.formatWith(platform, currency, preserveDecimals)
                    ),
                    available = if (hasOverdraft)
                        AccountBalance(
                            available,
                            available.formatWith(platform, currency, preserveDecimals)
                        )
                    else
                        AccountBalance.ZERO,
                    isOpen = account.isOpen,
                    hasProjection = hasProjection,
                    hasInterest = hasInterest,
                    currencyCode = currency.isoCode,
                    details = details
                )
            }

            AccountType.Loan -> {
                AccountUiModel.LoanAccountUiModel(
                    id = account.id,
                    name = account.name,
                    image = account.image,
                    balance = AccountBalance(
                        account.balance ?: BigDecimal.zero(),
                        account.balance.formatWith(platform, currency, preserveDecimals)
                    ),
                    isOpen = account.isOpen,
                    hasProjection = hasProjection,
                    hasInterest = hasInterest,
                    currencyCode = currency.isoCode,
                    details = details,
                    owe = when {
                        balance.abs().toDouble() < 1e-6 -> null
                        balance > BigDecimal.ZERO -> true
                        balance < BigDecimal.ZERO -> false
                        else -> null
                    }
                )
            }

            else -> AccountUiModel.GenericAccountUiModel(
                id = account.id,
                name = account.name,
                type = account.type,
                image = account.image,
                balance = AccountBalance(
                    account.balance ?: BigDecimal.zero(),
                    account.balance.formatWith(platform, currency, preserveDecimals)
                ),
                isOpen = account.isOpen,
                hasProjection = hasProjection,
                hasInterest = hasInterest,
                currencyCode = currency.isoCode,
                details = details
            )
        }
    }
}
