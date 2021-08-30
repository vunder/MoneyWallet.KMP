package ru.alexeystarchikov.moneywallet.currencies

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
import ru.alexeystarchikov.moneywallet.databinding.CurrencyItemMenuBinding
import ru.alexeystarchikov.moneywallet.models.Currency

class CurrencyMenuBottomSheetFragment private constructor(
    private val currency: Currency
) : BottomSheetDialogFragment() {
    var onRefreshRate: ((Currency) -> Unit)? = null
    var onEdit: ((Currency) -> Unit)? = null
    var onDelete: ((Currency) -> Unit)? = null
    var onSetAsMain: ((Currency) -> Unit)? = null

    override fun getTheme(): Int = R.style.BottomSheetDialogTheme

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        BottomSheetDialog(requireContext(), theme)

    @SuppressLint("SetTextI18n")
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = CurrencyItemMenuBinding.inflate(inflater, container, false)

        binding.currencyName.text = "${currency.name} [${currency.isoCode}, ${currency.suffix}]"
        binding.refreshRate.setOnClickListener { invoke(onRefreshRate) }
        binding.refreshRate.visibility = if (currency.isMain) View.GONE else View.VISIBLE
        binding.edit.setOnClickListener { invoke(onEdit) }
        binding.delete.setOnClickListener { invoke(onDelete) }
        binding.setAsMain.setOnClickListener { invoke(onSetAsMain) }
        binding.setAsMain.visibility = if (currency.isMain) View.GONE else View.VISIBLE

        return binding.root
    }

    private fun invoke(function: ((Currency) -> Unit)?) {
        lifecycleScope.launch {
            delay(200)
            function?.invoke(currency)
            dismissAllowingStateLoss()
        }
    }

    companion object {
        fun newInstance(currency: Currency) = CurrencyMenuBottomSheetFragment(currency)
    }
}
