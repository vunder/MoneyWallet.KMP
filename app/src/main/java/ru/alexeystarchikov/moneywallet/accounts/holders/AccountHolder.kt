package ru.alexeystarchikov.moneywallet.accounts.holders

import android.view.ContextMenu
import android.view.ContextMenu.ContextMenuInfo
import android.view.MenuInflater
import android.view.View
import android.view.View.OnCreateContextMenuListener
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.AccountDetailsActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import java.lang.ref.WeakReference
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.max

internal open class AccountHolder(
    view: View,
    menuInflater: MenuInflater
) : RecyclerView.ViewHolder(view), View.OnClickListener,
    OnCreateContextMenuListener {
    private val mImageView = itemView.findViewById<ImageView>(R.id.account_image)
    private val mNameTextView = itemView.findViewById<TextView>(R.id.account_name)
    private val mTypeTextView = itemView.findViewById<TextView>(R.id.account_type)
    private val mStatusTextView = itemView.findViewById<TextView>(R.id.account_closed)
    internal val mBalanceTextView = itemView.findViewById<TextView>(R.id.account_balance)
    val mReorderImageView: ImageView = itemView.findViewById(R.id.account_reorder)
    private var accountId: Int = 0
    private val menuInflaterReference = WeakReference(menuInflater)

    open fun bind(account: Account, currency: Currency, reorder: Boolean, accountDao: AccountDao) {
        accountId = account.id
        if (account.hasImage()) {
//                Bitmap bmp = BitmapFactory.decodeByteArray(mAccount.getImage(), 0,
//                        mAccount.getImage().length);
            try {
                val bmp = decodeSampledBitmapFromResource(account.image!!, 100, 100)
                mImageView.setImageBitmap(bmp)
            } catch (exception: Throwable) {
//                val properties: MutableMap<String, String> = HashMap()
//                properties["Source"] = "AccountListFragment AccountHolder.bind"
//                properties["Image size"] = account.image?.size?.toString() ?: ""
//                CrashesHelper.logError(exception, properties, listOf(ErrorAttachmentLog.attachmentWithBinary(account.image, "image.dat", "application/octet-stream")))
                mImageView.setImageResource(account.type.getImageResource())
            }
        } else {
            mImageView.setImageResource(account.type.getImageResource())
        }
        mStatusTextView.visibility = if (account.isOpen) View.GONE else View.VISIBLE
        mNameTextView.text = account.name
        if (account.balance == null) {
            account.balance = accountDao.getBalance(account.id)
        }
        when (account.type) {
            AccountType.BankAccount -> mTypeTextView.setText(R.string.account_type_bankaccount)
            AccountType.Cash -> mTypeTextView.setText(R.string.account_type_cash)
            AccountType.Credit -> mTypeTextView.setText(R.string.account_type_credit)
            AccountType.CreditCard -> mTypeTextView.setText(R.string.account_type_creditcard)
            AccountType.DebitCard -> mTypeTextView.setText(R.string.account_type_debitcard)
            AccountType.Investments -> mTypeTextView.setText(R.string.account_type_investments)
            AccountType.Loan -> mTypeTextView.setText(R.string.account_type_loan)
            AccountType.Other -> mTypeTextView.setText(R.string.account_type_other)
        }
        mBalanceTextView.text = currency.amountToText(account.balance)
        mBalanceTextView.setTextColor(
            ContextCompat.getColor(
                itemView.context,
                if (account.balance?.setScale(
                        max(currency.digits, 1) * 2,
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

    override fun onClick(v: View?) {
        //updating last used account
        val preferences = PreferenceManager.getDefaultSharedPreferences(itemView.context)
        preferences.edit().putInt(PreferencesHelper.LAST_USED_ACCOUNT_ID, accountId).apply()
        //launching account details
        val intent = newIntent(itemView.context, accountId)
        itemView.context.startActivity(intent)
    }

    override fun onCreateContextMenu(menu: ContextMenu?, v: View?, menuInfo: ContextMenuInfo?) {
        menuInflaterReference.get()?.inflate(R.menu.context_menu_account_item, menu)
    }

    init {
        itemView.setOnClickListener(this)
        itemView.setOnCreateContextMenuListener(this)
    }
}
