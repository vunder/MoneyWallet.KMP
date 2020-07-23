package ru.alexeystarchikov.moneywallet.models

import android.os.Parcelable
import androidx.room.*
import kotlinx.android.parcel.Parcelize
import ru.alexeystarchikov.moneywallet.BigDecimalUtils
import ru.alexeystarchikov.moneywallet.StringUtils
import java.math.BigDecimal

@Parcelize
@Entity(tableName = "Account", indices = [Index(name = "AccountCurrencyIndex", value = ["CurrencyCurrencyID"])])
@TypeConverters(AccountTypeTypeConverter::class, BigDecimalTypeConverter::class)
data class Account(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "AccountID")
        var id: Int = 0,

        @ColumnInfo(name = "Name")
        var name: String = "",

        @ColumnInfo(name = "Type")
        var type: AccountType = AccountType.Cash,

        @ColumnInfo(name = "CurrencyCurrencyID")
        var currencyId: Int = 0,

        @ColumnInfo(name = "Description")
        var description: String? = null,

        @ColumnInfo(name = "IsOpen")
        var isOpen: Boolean = true,

        @ColumnInfo(name = "Image")
        var image: ByteArray? = null,

        @ColumnInfo(name = "AdditionalInfo")
        var additionalInfo: String? = null,

        @ColumnInfo(name = "Balance")
        var balance: BigDecimal? = null,

        @ColumnInfo(name = "ConsiderBalance")
        var isConsiderBalance: Boolean = true
) : Parcelable {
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
        return id == otherAccount?.id &&
                !StringUtils.textChanged(name, otherAccount.name) &&
                !StringUtils.textChanged(description, otherAccount.description) &&
                !BigDecimalUtils.valueChanged(balance, otherAccount.balance)
    }

    override fun hashCode(): Int {
        var result = id
        result = 31 * result + name.hashCode()
        result = 31 * result + (description?.hashCode() ?: 0)
        result = 31 * result + (balance?.hashCode() ?: 0)
        return result
    }

    companion object {
        const val CREDIT_LIMIT_INFO = "CreditLimit"
        const val OVERDRAFT_INFO = "Overdraft"
        const val INTEREST_RATE_INFO = "InterestRate"
    }
}