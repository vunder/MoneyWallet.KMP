package ru.alexeystarchikov.moneywallet.Accounts

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.RecyclerView.OnIdClickListener
import ru.alexeystarchikov.moneywallet.databinding.ListItemTransactionTransferBinding
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*

class TransferHolder internal constructor(private val binding: ListItemTransactionTransferBinding, dateFormat: String, showTime: Boolean,
                                          clickListener: OnIdClickListener?,
                                          longClickListener: OnIdClickListener?) : RecyclerView.ViewHolder(binding.root) {
    private var transaction: Transaction? = null
    private val mDateFormat: SimpleDateFormat
    private val mTimeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val mShowTime: Boolean
    fun bind(transaction: Transaction,
             otherTransaction: Transaction?,
             balance: BigDecimal?,
             db: MoneyWalletDatabase,
             currencies: Dictionary<Int?, Currency>,
             accounts: Dictionary<Int?, Account>,
             projects: Dictionary<Int?, String?>,
             hasLocation: Boolean,
             hasImages: Boolean,
             isActive: Boolean) {
        this.transaction = transaction
        binding.transferIconLocation.visibility = if (hasLocation) View.VISIBLE else View.GONE
        binding.transferIconImages.visibility = if (hasImages) View.VISIBLE else View.GONE
        binding.transferIconConfirm.visibility = if (transaction.isConfirmed) View.VISIBLE else View.GONE
        val year = DateTimeHelper.getYear(transaction.date)
        if (year != DateTimeHelper.getYear()) {
            binding.transferDateYear.text = year.toString() //Integer.toString(year));
            binding.transferDateYear.visibility = View.VISIBLE
        } else {
            binding.transferDateYear.visibility = View.GONE
        }
        binding.transferDate.text = mDateFormat.format(transaction.date)
        if (mShowTime) {
            binding.transferTime.text = mTimeFormat.format(transaction.date)
        }
        if (transaction.number != null && transaction.number!!.trim { it <= ' ' }.isNotEmpty()) {
            binding.transferNumber.visibility = View.VISIBLE
            binding.transferNumber.text = transaction.number!!.trim { it <= ' ' }
        } else {
            binding.transferNumber.visibility = View.GONE
        }
        binding.transferAmount.text = currencies[transaction.accountId].amountToText(transaction.amount)
        if (balance != null) {
            binding.transferAccountNameOrBalance.text = currencies[transaction.accountId].amountToText(balance)
            binding.transferAccountNameOrBalance.visibility = View.VISIBLE
        } else {
            binding.transferAccountNameOrBalance.visibility = View.GONE
        }
        if (accounts[transaction.accountId].type == AccountType.Loan) {
            if (transaction.amount > BigDecimal.ZERO) {
                binding.transferSource.text = itemView.context.getString(R.string.transfer_from_debt_to_account_positive)
            } else {
                binding.transferSource.text = itemView.context.getString(R.string.transfer_from_debt_to_account_negative)
            }
            if (otherTransaction != null) {
                binding.transferDest.text = String.format(
                        "[%s]",
                        accounts[otherTransaction.accountId].name
                )
            }
        } else if (otherTransaction != null) {
            if (db.transactionDao.getTransactionAccountType(otherTransaction.accountId)
                    == AccountType.Loan) {
                if (transaction.amount > BigDecimal.ZERO) {
                    binding.transferSource.text = itemView.context.getString(R.string.transfer_from_account_to_debt_positive)
                } else {
                    binding.transferSource.text = itemView.context.getString(R.string.transfer_from_account_to_debt_negative)
                }
                binding.transferDest.text = String.format(
                        "[%s]",
                        accounts[otherTransaction.accountId].name
                )
            } else {
                binding.transferDest.text = String.format(
                        itemView.context.getString(R.string.transfer_dest),
                        accounts[if (transaction.amount < BigDecimal.ZERO) otherTransaction.accountId else transaction.accountId].name
                )
                binding.transferSource.text = String.format(
                        itemView.context.getString(R.string.transfer_source),
                        accounts[if (transaction.amount < BigDecimal.ZERO) transaction.accountId else otherTransaction.accountId].name
                )
            }
        }
        if (transaction.projectId != null) {
            binding.transferProject.text = projects[transaction.projectId]
            binding.transferProject.visibility = View.VISIBLE
        } else {
            binding.transferProject.visibility = View.GONE
        }
        var memo = if (transaction.memo != null) transaction.memo!!.trim { it <= ' ' }.replace("\r", "\r\n").replace("\r\n\n", "\r\n") else ""
        if (memo.isNotEmpty()) {
            memo = MemoTemplatesHelper.processTemplates(itemView.context, memo,
                    transaction.date)
            binding.transferMemo.text = memo
            binding.transferMemo.visibility = View.VISIBLE
        } else {
            binding.transferMemo.visibility = View.GONE
        }
        itemView.isActivated = isActive
        binding.selectionIcon.visibility = if (isActive) View.VISIBLE else View.GONE
    }

    init {
        if (clickListener != null) {
            itemView.setOnClickListener { clickListener.onClick(transaction!!.id.toLong()) }
        }
        if (longClickListener != null) {
            itemView.setOnLongClickListener {
                longClickListener.onClick(transaction!!.id.toLong())
                true
            }
        }
        mShowTime = showTime
        binding.transferTime.visibility = if (mShowTime) View.VISIBLE else View.GONE
        mDateFormat = SimpleDateFormat(dateFormat, Locale.getDefault())
    }
}