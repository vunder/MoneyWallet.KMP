package ru.alexeystarchikov.moneywallet.accounts

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.ListItemTransactionTransferBinding
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper
import ru.alexeystarchikov.moneywallet.helpers.getDateYear
import ru.alexeystarchikov.moneywallet.helpers.removeLineBreaks
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*

class TransferHolder(
        private val binding: ListItemTransactionTransferBinding,
        dateFormat: String,
        showTime: Boolean,
        private val clickListener: ((Int) -> Unit)?,
        private val longClickListener: ((Int, Int) -> Unit)?
) : RecyclerView.ViewHolder(binding.root), IdHolder {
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
        val year = transaction.date.getDateYear()
        if (year != DateTimeHelper.year) {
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
            binding.transferSource.text =
                    if (transaction.amount > BigDecimal.ZERO)
                        itemView.context.getString(R.string.transfer_from_debt_to_account_positive)
                    else
                        itemView.context.getString(R.string.transfer_from_debt_to_account_negative)
            if (otherTransaction != null) {
                binding.transferDest.text = String.format(
                        "[%s]",
                        accounts[otherTransaction.accountId].name
                )
            }
        } else if (otherTransaction != null) {
            if (db.transactionDao.getTransactionAccountType(otherTransaction.accountId)
                    == AccountType.Loan) {
                binding.transferSource.text =
                        if (transaction.amount > BigDecimal.ZERO)
                            itemView.context.getString(R.string.transfer_from_account_to_debt_positive)
                        else
                            itemView.context.getString(R.string.transfer_from_account_to_debt_negative)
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
        var memo = transaction.memo?.trim { it <= ' ' }?.removeLineBreaks()
        if (!memo.isNullOrBlank()) {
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

    override val id: Int
        get() = transaction?.id ?: -1

    init {
        if (clickListener != null) {
            itemView.setOnClickListener { clickListener.invoke(transaction!!.id) }
        }
        if (longClickListener != null) {
            itemView.setOnLongClickListener {
                longClickListener.invoke(transaction!!.id, this.bindingAdapterPosition)
                true
            }
        }
        mShowTime = showTime
        binding.transferTime.visibility = if (mShowTime) View.VISIBLE else View.GONE
        mDateFormat = SimpleDateFormat(dateFormat, Locale.getDefault())
    }
}
