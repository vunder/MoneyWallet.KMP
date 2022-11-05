package ru.alexeystarchikov.moneywallet.accounts

import android.annotation.SuppressLint
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.databinding.AccountDetailsMenuBinding
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.models.Account

class AccountDetailsBottomSheetFragment private constructor(
    private val mAccount: AccountWithCurrency,
    private val mDetails: Map<String, String>
) : BottomSheetDialogFragment() {
    var onEditAccount: ((Account) -> Unit)? = null

    override fun getTheme(): Int = R.style.BottomSheetDialogTheme

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        BottomSheetDialog(requireContext(), theme)

    @SuppressLint("SetTextI18n")
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = AccountDetailsMenuBinding.inflate(inflater, container, false)

        if (mAccount.account.hasImage() && mAccount.account.image != null) {
            try {
                val bmp = decodeSampledBitmapFromResource(mAccount.account.image!!, 100, 100)
                binding.accountImage.setImageBitmap(bmp)
            } catch (e: Exception) {
                binding.accountImage.setImageResource(mAccount.account.type.getImageResource())
            }
        } else {
            binding.accountImage.setImageResource(mAccount.account.type.getImageResource())
        }
        binding.accountName.text = "${mAccount.account.name} [${mAccount.currency.isoCode}]"
//        binding.edit.setOnClickListener {
//            lifecycleScope.launch {
//                delay(200)
//                onEditAccount?.invoke(mAcount.account)
//                dismissAllowingStateLoss()
//            }
//        }
        binding.propertyList.adapter = DetailsAdapter(mDetails.entries.toList(), inflater)
//        binding.creditLimit.text = mDetails[Account.CREDIT_LIMIT_INFO]
//        binding.statementDate.text = mDetails["StatementDate"]
//        binding.statementDateBalance.text = mDetails["StatementDateBalance"]
//        binding.daysToPayback.text = mDetails["DaysToPayback"]

        return binding.root
    }

    class DetailsAdapter(
        private val mItems: List<Map.Entry<String, String>>,
        private val inflater: LayoutInflater
    ) : BaseAdapter() {

        internal class ViewHolder {
            var title: TextView? = null
            var text: TextView? = null
        }

        override fun getCount(): Int = mItems.size

        override fun getItem(position: Int): Any = mItems[position]

        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            var rowView = convertView

            // reuse views
            var viewHolder = ViewHolder()
            if (rowView == null) {
                rowView = inflater.inflate(R.layout.list_item_account_details_info, parent, false)
                viewHolder.title = rowView.findViewById(R.id.title)
                viewHolder.text = rowView.findViewById(R.id.text)
                rowView.tag = viewHolder
            } else {
                viewHolder = rowView.tag as ViewHolder
            }

            viewHolder.title?.text = mItems[position].key
            viewHolder.text?.text = mItems[position].value

            return rowView!!
        }
    }

    companion object {
        fun newInstance(account: AccountWithCurrency, details: Map<String, String>) =
            AccountDetailsBottomSheetFragment(account, details)
    }
}
