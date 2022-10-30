package ru.alexeystarchikov.moneywallet.accounts

import android.annotation.SuppressLint
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
        binding.creditLimit.text = mDetails[Account.CREDIT_LIMIT_INFO]
        binding.statementDate.text = mDetails["StatementDate"]
        binding.statementDateBalance.text = mDetails["StatementDateBalance"]
        binding.daysToPayback.text = mDetails["DaysToPayback"]

        return binding.root
    }

    companion object {
        fun newInstance(account: AccountWithCurrency, details: Map<String, String>) =
            AccountDetailsBottomSheetFragment(account, details)
    }
}
