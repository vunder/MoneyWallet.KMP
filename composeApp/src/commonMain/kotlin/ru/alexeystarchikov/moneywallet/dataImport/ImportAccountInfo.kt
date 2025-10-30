package ru.alexeystarchikov.moneywallet.dataImport

import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import com.ionspin.kotlin.bignum.decimal.BigDecimal

data class ImportAccountInfo(
    val sourceName: String,
    val allowSelectExistingAccount: Boolean,
    var useExistingAccount: Boolean,
    var existingAccount: Account,
    var name: String,
    var type: AccountType,
    var currency: Currency,
    var description: String,
    var isOpen: Boolean,
    var startBalance: BigDecimal,
    var startBalanceDate: LocalDateTime
)
