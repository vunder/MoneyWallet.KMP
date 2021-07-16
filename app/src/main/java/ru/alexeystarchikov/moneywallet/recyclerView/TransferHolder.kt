package ru.alexeystarchikov.moneywallet.recyclerView

import android.annotation.SuppressLint
import android.view.View
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.IdHolder
import ru.alexeystarchikov.moneywallet.databinding.ListItemTransactionTransferBinding
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper
import ru.alexeystarchikov.moneywallet.helpers.getDateYear
import ru.alexeystarchikov.moneywallet.helpers.removeLineBreaks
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

    fun bind(
        transaction: Transaction,
        otherTransaction: Transaction?,
        db: MoneyWalletDatabase,
        currencies: Dictionary<Int?, Currency>,
        accounts: Dictionary<Int?, String?>,
        accounts1: Dictionary<Int?, Boolean?>,
        projects: Dictionary<Int?, String?>,
        hasLocation: Boolean,
        hasImages: Boolean,
        isActive: Boolean
    ) {
        this.transaction = transaction
        binding.root.background = if (!accounts1[transaction.accountId]!!) ContextCompat.getDrawable(itemView.context, R.drawable.disabled_transaction_background) else null
        binding.transferIconLocation.visibility = if (hasLocation) View.VISIBLE else View.GONE
        binding.transferIconImages.visibility = if (hasImages) View.VISIBLE else View.GONE
        binding.transferIconConfirm.visibility =
            if (transaction.isConfirmed) View.VISIBLE else View.GONE
        val year = this.transaction!!.date.getDateYear()
        if (year != DateTimeHelper.year) {
            binding.transferDateYear.text = year.toString() //Integer.toString(year));
            binding.transferDateYear.visibility = View.VISIBLE
        } else {
            binding.transferDateYear.visibility = View.GONE
        }
        binding.transferDate.text = mDateFormat.format(this.transaction!!.date)
        if (mShowTime) {
            binding.transferTime.text = mTimeFormat.format(this.transaction!!.date)
        }
        if (this.transaction!!.number != null && this.transaction!!.number!!.trim { it <= ' ' }
                .isNotEmpty()) {
            binding.transferNumber.visibility = View.VISIBLE
            binding.transferNumber.text = this.transaction!!.number!!.trim { it <= ' ' }
        } else {
            binding.transferNumber.visibility = View.GONE
        }
        binding.transferAmount.text =
            currencies[this.transaction!!.accountId].amountToText(this.transaction!!.amount)
        binding.transferAccountNameOrBalance.text = accounts[this.transaction!!.accountId]
        val account = db.accountDao[this.transaction!!.accountId]
        if (account != null && account.type == AccountType.Loan) {
            binding.transferSource.text = binding.root.context.getString(
                if (this.transaction!!.amount > BigDecimal.ZERO)
                    R.string.transfer_from_debt_to_account_positive
                else
                    R.string.transfer_from_debt_to_account_negative
            )

            binding.transferDest.text = String.format(
                "[%s]",
                if (otherTransaction != null) accounts[otherTransaction.accountId] else "<unknown>"
            )
        } else if (otherTransaction != null) {
            if (db.transactionDao.getTransactionAccountType(otherTransaction.accountId)
                == AccountType.Loan
            ) {
                binding.transferSource.text = binding.root.context.getString(
                    if (this.transaction!!.amount > BigDecimal.ZERO)
                        R.string.transfer_from_account_to_debt_positive
                    else
                        R.string.transfer_from_account_to_debt_negative
                )
                @SuppressLint("SetTextI18n")
                binding.transferDest.text = "[${accounts[otherTransaction.accountId]}]"
            } else {
                binding.transferDest.text = String.format(
                    binding.root.context.getString(if (this.transaction!!.amount < BigDecimal.ZERO) R.string.transfer_source else R.string.transfer_dest),
                    accounts[this.transaction!!.accountId]
                )
                binding.transferSource.text = String.format(
                    binding.root.context.getString(if (this.transaction!!.amount < BigDecimal.ZERO) R.string.transfer_dest else R.string.transfer_source),
                    accounts[otherTransaction.accountId]
                )
            }
        }
        if (this.transaction!!.projectId != null) {
            binding.transferProject.text = projects[this.transaction!!.projectId]
            binding.transferProject.visibility = View.VISIBLE
        } else {
            binding.transferProject.visibility = View.GONE
        }
        var memo = this.transaction!!.memo?.trim { it <= ' ' }?.removeLineBreaks()
        if (!memo.isNullOrBlank()) {
            memo = MemoTemplatesHelper.processTemplates(
                binding.root.context, memo,
                this.transaction!!.date
            )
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

    override val id: Int
        get() = transaction?.id ?: 0
}
