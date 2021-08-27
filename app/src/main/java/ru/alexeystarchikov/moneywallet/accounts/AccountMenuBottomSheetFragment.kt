package ru.alexeystarchikov.moneywallet.accounts

import android.annotation.SuppressLint
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.databinding.AccountItemMenuBinding
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.models.Account

class AccountMenuBottomSheetFragment private constructor(
    private val account: AccountWithCurrency
) : BottomSheetDialogFragment() {
    var onEditAccount: ((Account) -> Unit)? = null
    var onDeleteAccount: ((Account) -> Unit)? = null

    override fun getTheme(): Int = R.style.BottomSheetDialogTheme

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        BottomSheetDialog(requireContext(), theme)

    @SuppressLint("SetTextI18n")
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = AccountItemMenuBinding.inflate(inflater, container, false)

        if (account.account.hasImage() && account.account.image != null) {
            try {
                val bmp = decodeSampledBitmapFromResource(account.account.image!!, 100, 100)
                binding.accountImage.setImageBitmap(bmp)
            } catch (e: Exception) {
                binding.accountImage.setImageResource(account.account.type.getImageResource())
            }
        } else {
            binding.accountImage.setImageResource(account.account.type.getImageResource())
        }
        binding.accountName.text = "${account.account.name} [${account.currency.isoCode}]"
        binding.edit.setOnClickListener {
            lifecycleScope.launch {
                delay(200)
                onEditAccount?.invoke(account.account)
                dismissAllowingStateLoss()
            }
        }
        binding.delete.setOnClickListener {
            lifecycleScope.launch {
                delay(200)
                onDeleteAccount?.invoke(account.account)
                dismissAllowingStateLoss()
            }
        }

        return binding.root
    }

    companion object {
        fun newInstance(account: AccountWithCurrency) = AccountMenuBottomSheetFragment(account)
    }
}
