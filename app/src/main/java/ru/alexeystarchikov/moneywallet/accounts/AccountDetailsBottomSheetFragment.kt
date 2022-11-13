package ru.alexeystarchikov.moneywallet.accounts

import android.annotation.SuppressLint
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.databinding.AccountDetailsMenuBinding
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.helpers.getPixels
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.recyclerView.VerticalSpaceItemDecoration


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
        binding.propertyList.layoutManager = LinearLayoutManager(context)
        binding.propertyList.adapter = DetailsAdapter(mDetails.entries.toList())
        binding.propertyList.addItemDecoration(VerticalSpaceItemDecoration(requireContext().getPixels(16)))

        return binding.root
    }

    class DetailsHolder(
        itemView: View
    ) : RecyclerView.ViewHolder(itemView) {
        private val mTitleView: TextView = itemView.findViewById(R.id.title)
        private val mValueView: TextView = itemView.findViewById(R.id.text)

        fun setData(key: String, value: String) {
            mTitleView.text = key
            mValueView.text = value
        }
    }

    class DetailsAdapter(
        private val mItems: List<Map.Entry<String, String>>
    ) : RecyclerView.Adapter<DetailsHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DetailsHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return DetailsHolder(
                layoutInflater.inflate(
                    R.layout.list_item_account_details_info,
                    parent,
                    false
                )
            )
        }

        override fun onBindViewHolder(holder: DetailsHolder, position: Int) {
            val item = mItems[position]
            val id = holder.itemView.context.resources.getIdentifier(
                "account_details_${item.key}",
                "string",
                holder.itemView.context.packageName
            )
            val title = if (id > 0)
                holder.itemView.context.getString(id)
            else
                item.key
            holder.setData(title, item.value)
        }

        override fun getItemCount(): Int = mItems.size

        init {
//            val packageName: String = getPackageName()
//            val resId: Int = getResources().getIdentifier(aString, "string", packageName)
        }
    }

    companion object {
        fun newInstance(account: AccountWithCurrency, details: Map<String, String>) =
            AccountDetailsBottomSheetFragment(account, details)
    }
}
