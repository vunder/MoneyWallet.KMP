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
                else
                    requireArguments().getSerializable(ARG_AMOUNT) as? BigDecimal,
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

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        mViewModel.sourceCurrencyTitle()
            .observe(requireActivity()) { x: String? -> binding.currencyFrom.text = x }
        mViewModel.destCurrencyTitle()
            .observe(requireActivity()) { x: String? -> binding.currencyDest.text = x }
        mViewModel.currencyCode()
            .observe(requireActivity()) { x: String? -> binding.destCurrencyOne.text = x }
        mViewModel.rateText().observe(requireActivity()) { text: String? ->
            val oldText = binding.destAmountSourceCurrency.text?.toString()
            if (text != oldText) {
                binding.destAmountSourceCurrency.setText(text)
            }
        }
        mViewModel.rateCode()
            .observe(requireActivity()) { x: String? -> binding.sourceCurrencyMany.text = x }
        mViewModel.sourceAmountText()
            .observe(requireActivity()) { x: String? -> binding.sourceAmountSourceCurrency.setText(x) }
        mViewModel.sourceCode()
            .observe(requireActivity()) { x: String? -> binding.sourceCurrencyOne.text = x }
        mViewModel.destAmountText().observe(requireActivity()) { text: String? ->
            val oldText = binding.destAmountDestCurrency.text?.toString()
            if (text != oldText) {
                binding.destAmountDestCurrency.setText(text)
            }
        }
        mViewModel.destCode()
            .observe(requireActivity()) { x: String? -> binding.destCurrencyMany.text = x }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun refreshRate() {
        lifecycleScope.launch {
            currencyInfoRepository.getCurrencyRate(
                mViewModel.sourceCode().value ?: "",
                mViewModel.destCode().value ?: ""
            )
                .catch {
                    CrashesHelper.logError(it, "CurrencyTransferDialogFragment.refreshRate")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(
                            context,
                            "Error while getting rate for ${mViewModel.sourceCode().value}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
                .collect {
                    if (it == null || it.code.isBlank())
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                context,
                                "Rate for ${mViewModel.sourceCode().value} not found",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    else
                        mViewModel.updateRate(it.rate)
                }
        }
    }

    private fun setupView() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.destAmountSourceCurrency.collectLatestChange { mViewModel.updateRate(it) }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.destAmountDestCurrency.collectLatestChange { mViewModel.updateAmount(it) }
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
            amount: BigDecimal?,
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
