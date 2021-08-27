package ru.alexeystarchikov.moneywallet.accounts.holders

import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.AccountDetailsActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.models.AccountType
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.max

internal open class AccountHolder(
    view: View,
    private val contextMenuHandler: ((AccountWithCurrency) -> Unit)?
) : RecyclerView.ViewHolder(view) {
    private val mImageView = itemView.findViewById<ImageView>(R.id.account_image)
    private val mNameTextView = itemView.findViewById<TextView>(R.id.account_name)
    private val mTypeTextView = itemView.findViewById<TextView>(R.id.account_type)
    private val mStatusTextView = itemView.findViewById<TextView>(R.id.account_closed)
    internal val mBalanceTextView = itemView.findViewById<TextView>(R.id.account_balance)
    val mReorderImageView: ImageView = itemView.findViewById(R.id.account_reorder)
    private var account: AccountWithCurrency? = null

    open fun bind(account: AccountWithCurrency, reorder: Boolean, accountDao: AccountDao) {
        this.account = account
        if (account.account.hasImage()) {
//                Bitmap bmp = BitmapFactory.decodeByteArray(mAccount.getImage(), 0,
//                        mAccount.getImage().length);
            try {
                val bmp = decodeSampledBitmapFromResource(account.account.image!!, 100, 100)
                mImageView.setImageBitmap(bmp)
            } catch (exception: Throwable) {
//                val properties: MutableMap<String, String> = HashMap()
//                properties["Source"] = "AccountListFragment AccountHolder.bind"
//                properties["Image size"] = account.image?.size?.toString() ?: ""
//                CrashesHelper.logError(exception, properties, listOf(ErrorAttachmentLog.attachmentWithBinary(account.image, "image.dat", "application/octet-stream")))
                mImageView.setImageResource(account.account.type.getImageResource())
            }
        } else {
            mImageView.setImageResource(account.account.type.getImageResource())
        }
        mStatusTextView.visibility = if (account.account.isOpen) View.GONE else View.VISIBLE
        mNameTextView.text = account.account.name
        if (account.account.balance == null) {
            account.account.balance = accountDao.getBalance(account.account.id)
        }
        when (account.account.type) {
            AccountType.BankAccount -> mTypeTextView.setText(R.string.account_type_bankaccount)
            AccountType.Cash -> mTypeTextView.setText(R.string.account_type_cash)
            AccountType.Credit -> mTypeTextView.setText(R.string.account_type_credit)
            AccountType.CreditCard -> mTypeTextView.setText(R.string.account_type_creditcard)
            AccountType.DebitCard -> mTypeTextView.setText(R.string.account_type_debitcard)
            AccountType.Investments -> mTypeTextView.setText(R.string.account_type_investments)
            AccountType.Loan -> mTypeTextView.setText(R.string.account_type_loan)
            AccountType.Other -> mTypeTextView.setText(R.string.account_type_other)
        }
        mBalanceTextView.text = account.currency.amountToText(account.account.balance)
        mBalanceTextView.setTextColor(
            ContextCompat.getColor(
                itemView.context,
                if (account.account.balance?.setScale(
                        max(account.currency.digits, 1) * 2,
                        RoundingMode.HALF_UP
                    ) ?: BigDecimal.ZERO < BigDecimal.ZERO
                )
                    R.color.accountNegativeBalance
                else
                    R.color.accountPositiveBalance
            )
        )
        mReorderImageView.visibility = if (reorder) View.VISIBLE else View.GONE
    }

    init {
        itemView.setOnClickListener {
            val preferences = PreferenceManager.getDefaultSharedPreferences(itemView.context)
            preferences.edit().putInt(PreferencesHelper.LAST_USED_ACCOUNT_ID, account?.account?.id ?: 0)
                .apply()
            //launching account details
            val intent = newIntent(itemView.context, account?.account?.id ?: 0)
            itemView.context.startActivity(intent)
        }
        itemView.setOnCreateContextMenuListener { _, _, _ -> contextMenuHandler?.invoke(account!!) }
    }
}
