package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.dialogs.viewModels.CurrencyConvertViewModel
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.core.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.databinding.DialogCurrencyTransferBinding
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfoRepository
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class CurrencyTransferDialogFragment : DialogFragment() {
    private var mListener: ((BigDecimal?) -> Unit)? = null

    private fun setOnCurrencyTransferDialogListener(listener: (amount: BigDecimal?) -> Unit) {
        mListener = listener
    }

    private fun raiseAmount(amount: BigDecimal?) {
        mListener?.invoke(amount)
    }

    @Inject
    lateinit var currencyInfoRepository: CurrencyInfoRepository

    private val mViewModel: CurrencyConvertViewModel by activityViewModels()
    private var _binding: DialogCurrencyTransferBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null && arguments != null) {
            mViewModel.init(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    requireArguments().getSerializable(ARG_AMOUNT, BigDecimal::class.java)
                        ?: BigDecimal.ZERO
                else
                    requireArguments().getSerializable(ARG_AMOUNT) as? BigDecimal
                        ?: BigDecimal.ZERO,
                requireArguments().getUUID(ARG_SOURCE_CURRENCY),
                requireArguments().getUUID(ARG_DEST_CURRENCY),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    requireArguments().getSerializable(ARG_DEST_AMOUNT, BigDecimal::class.java)
                else
                    requireArguments().getSerializable(ARG_DEST_AMOUNT) as? BigDecimal,
            )
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogCurrencyTransferBinding.inflate(layoutInflater, null, false)
        setupView()

        return AlertDialog.Builder(requireContext())
            .setTitle(R.string.currency_transfer)
            .setView(binding.root)
            .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int ->
                raiseAmount(
                    mViewModel.destAmount().value
                )
            }
            .setNegativeButton(R.string.dialog_cancel) { _: DialogInterface?, _: Int ->
                raiseAmount(
                    null
                )
            }
            .setCancelable(true)
            .create()
            .apply {
                setCanceledOnTouchOutside(false)
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun refreshRate() {
        lifecycleScope.launch {
            combine(mViewModel.sourceCurrency, mViewModel.destCurrency) { source, dest ->
                source to dest
            }
                .take(1)
                .onEach { (source, dest) ->
                    currencyInfoRepository.getCurrencyRate(source.isoCode, dest.isoCode)
                        .catch {
                            CrashesHelper.logError(it, "CurrencyTransferDialogFragment.refreshRate")
                            withContext(Dispatchers.Main) {
                                Toast.makeText(
                                    context,
                                    "Error while getting rate for ${source.isoCode}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                        .collect {
                            if (it == null || it.code.isBlank())
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(
                                        context,
                                        "Rate for ${source.isoCode} not found",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            else
                                mViewModel.updateRate(it.rate)
                        }
                }
                .collect()
        }
    }

    private fun setupView() {
        binding.destAmountDestCurrency.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus)
                lifecycleScope.launch {
                    val newText = mViewModel.destAmountText().first()
                    if (binding.destAmountDestCurrency.text?.toString() != newText)
                        binding.destAmountDestCurrency.setText(newText)
                }
        }
        binding.destAmountSourceCurrency.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus)
                lifecycleScope.launch {
                    val newText = mViewModel.rateText().first()
                    if (binding.destAmountSourceCurrency.text?.toString() != newText)
                        binding.destAmountSourceCurrency.setText(newText)
                }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    binding.destAmountSourceCurrency.collectLatestChange { mViewModel.updateRate(it) }
                }
                launch {
                    binding.destAmountDestCurrency.collectLatestChange { mViewModel.updateAmount(it) }
                }
                launch {
                    mViewModel.currencyCode().collect { binding.destCurrencyOne.text = it }
                }
                launch {
                    mViewModel.rateText().collect {
                        val oldText = binding.destAmountSourceCurrency.text?.toString()
                        if (it != oldText && !binding.destAmountSourceCurrency.isFocused) {
                            binding.destAmountSourceCurrency.setText(it)
                        }
                    }
                }
                launch {
                    mViewModel.rateCode().collect { binding.sourceCurrencyMany.text = it }
                }
                launch {
                    mViewModel.sourceAmountText()
                        .collect { binding.sourceAmountSourceCurrency.setText(it) }
                }
                launch {
                    mViewModel.sourceCurrency.collect {
                        binding.currencyFrom.text = "${it.name}, ${it.suffix}"
                        binding.sourceCurrencyOne.text = it.isoCode
                    }
                }
                launch {
                    mViewModel.destAmountText().collect {
                        val oldText = binding.destAmountDestCurrency.text?.toString()
                        if (it != oldText && !binding.destAmountDestCurrency.isFocused) {
                            binding.destAmountDestCurrency.setText(it)
                        }
                    }
                }
                launch {
                    mViewModel.destCurrency.collect {
                        binding.currencyDest.text = "${it.name}, ${it.suffix}"
                        binding.destCurrencyMany.text = it.isoCode
                    }
                }
            }
        }
        binding.refreshButton.setOnClickListener { refreshRate() }
    }

    companion object {
        private val ARG_AMOUNT = CurrencyTransferDialogFragment::class.java.simpleName + ".AMOUNT"
        private val ARG_SOURCE_CURRENCY =
            CurrencyTransferDialogFragment::class.java.simpleName + ".SOURCE_CURRENCY"
        private val ARG_DEST_CURRENCY =
            CurrencyTransferDialogFragment::class.java.simpleName + ".DEST_CURRENCY"
        private val ARG_DEST_AMOUNT =
            CurrencyTransferDialogFragment::class.java.simpleName + ".DEST_AMOUNT"

        fun transfer(
            fragmentManager: FragmentManager,
            amount: BigDecimal,
            sourceCurrencyId: UUID,
            destCurrencyId: UUID,
            destAmount: BigDecimal?
        ) = channelFlow {
            CurrencyTransferDialogFragment().apply {
                arguments = Bundle().apply {
                    putSerializable(ARG_AMOUNT, amount)
                    putUUID(ARG_SOURCE_CURRENCY, sourceCurrencyId)
                    putUUID(ARG_DEST_CURRENCY, destCurrencyId)
                    putSerializable(ARG_DEST_AMOUNT, destAmount)
                }
                setOnCurrencyTransferDialogListener { result ->
                    lifecycleScope.launch {
                        if (result != null) {
                            this@channelFlow.send(result)
                            this@channelFlow.close()
                        }
                    }
                }
                show(fragmentManager, "CurrencyTransferDialogFragment")
            }
            awaitClose()
        }
    }
}
