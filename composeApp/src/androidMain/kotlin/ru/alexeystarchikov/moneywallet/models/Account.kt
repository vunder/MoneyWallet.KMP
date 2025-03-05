package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.UuidSerializer
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.BigDecimalSerializer
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Serializable
@Entity(
    tableName = "Account",
    indices = [
        Index(name = "AccountCurrencyIndex", value = ["CurrencyCurrencyID"]),
        Index(name = "AccountIdIndex", value = ["AccountID"])
    ]
)
@TypeConverters(AccountTypeTypeConverter::class, BigDecimalTypeConverter::class)
data class Account(
    @Serializable(with = UuidSerializer::class)
    @PrimaryKey
    @ColumnInfo(name = "AccountID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String = "",

    @ColumnInfo(name = "Type")
    var type: AccountType = AccountType.Cash,

    @Serializable(with = UuidSerializer::class)
    @ColumnInfo(name = "CurrencyCurrencyID")
    var currencyId: Uuid = emptyGuid(),

    @ColumnInfo(name = "Description")
    var description: String? = null,

    @ColumnInfo(name = "IsOpen")
    var isOpen: Boolean = true,

    @ColumnInfo(name = "Image")
    var image: ByteArray? = null,

    @ColumnInfo(name = "AdditionalInfo")
    var additionalInfo: String? = null,

    @Serializable(with = BigDecimalSerializer::class)
    @ColumnInfo(name = "Balance")
    var balance: BigDecimal? = null,

    @ColumnInfo(name = "ConsiderBalance")
    var isConsiderBalance: Boolean = true
) : SyncModel() {
    constructor(name: String, type: AccountType, currency: Currency) : this(
        name = name,
        type = type,
        currencyId = currency.id
    )

    fun hasImage(): Boolean {
        return image?.isNotEmpty() == true
    }

    override fun equals(other: Any?): Boolean {
        if (super.equals(other)) return true
        val otherAccount = other as Account?
        return id == otherAccount?.id
                && name == otherAccount.name
                && description == otherAccount.description
                && balance == otherAccount.balance
    }

    override fun hashCode(): Int = super.hashCode()

    companion object {
        const val CREDIT_LIMIT_INFO = "CreditLimit"
        const val OVERDRAFT_INFO = "Overdraft"
        const val INTEREST_RATE_INFO = "InterestRate"
        const val INCOME_TAX = "IncomeTax"
        const val GRACE_PERIOD = "GracePeriod"
        const val GRACE_PERIOD_DAY = "StatementDay"
        const val SAVING_ACCOUNT_START_DATE = "SavingStartDate"
        const val SAVING_ACCOUNT_END_DATE = "SavingEndDate"

        val UNKNOWN = Account(
            name = "<unknown account>",
            isOpen = false,
            balance = BigDecimal.ZERO
        )
    }
}
