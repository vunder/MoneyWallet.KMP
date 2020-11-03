package ru.alexeystarchikov.moneywallet.Dialogs

import android.app.AlertDialog
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.ViewModelProvider
import io.reactivex.rxjava3.core.Maybe
import io.reactivex.rxjava3.core.MaybeEmitter
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.catch
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Dialogs.ViewModels.CurrencyConvertViewModel
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogCurrencyTransferBinding
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.rxExtensions.RxTextView
import ru.alexeystarchikov.moneywallet.rxExtensions.RxView
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfoRepository
import java.math.BigDecimal
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class CurrencyTransferDialogFragment : DialogFragment() {
    private var mListener: ((BigDecimal?) -> Unit)? = null
    private val job = Job()
    private val scope = GlobalScope + job

    private fun setOnCurrencyTransferDialogListener(listener: (amount: BigDecimal?) -> Unit) {
        mListener = listener
    }

    private fun raiseAmount(amount: BigDecimal?) {
        mListener?.invoke(amount)
    }

    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var currencyInfoRepository: CurrencyInfoRepository

    private var mViewModel: CurrencyConvertViewModel? = null
    private var _binding: DialogCurrencyTransferBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
        mViewModel = ViewModelProvider(this, viewModelFactory).get(CurrencyConvertViewModel::class.java)
        if (savedInstanceState == null && arguments != null) {
            mViewModel!!.init(
                requireArguments().getSerializable(ARG_AMOUNT) as BigDecimal?,
                requireArguments().getInt(ARG_SOURCE_CURRENCY),
                requireArguments().getInt(ARG_DEST_CURRENCY))
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogCurrencyTransferBinding.inflate(LayoutInflater.from(context), null, false)
        setupView()

        return AlertDialog.Builder(context)
            .setTitle(R.string.currency_transfer)
            .setView(binding.root)
            .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int -> raiseAmount(mViewModel!!.destAmount().value) }
            .setNegativeButton(R.string.dialog_cancel) { _: DialogInterface?, _: Int -> raiseAmount(null) }
            .setCancelable(true)
            .create()
            .apply {
                setCanceledOnTouchOutside(false)
            }
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        mViewModel!!.sourceCurrencyTitle().observe(requireActivity()) { x: String? -> binding.currencyFrom.text = x }
        mViewModel!!.destCurrencyTitle().observe(requireActivity()) { x: String? -> binding.currencyDest.text = x }
        mViewModel!!.currencyCode().observe(requireActivity()) { x: String? -> binding.destCurrencyOne.text = x }
        mViewModel!!.rateText().observe(requireActivity()) { text: String? ->
            val oldText = binding.destAmountSourceCurrency.text?.toString()
            if (text != oldText) {
                binding.destAmountSourceCurrency.setText(text)
            }
        }
        mViewModel!!.rateCode().observe(requireActivity()) { x: String? -> binding.sourceCurrencyMany.text = x }
        mViewModel!!.sourceAmountText().observe(requireActivity()) { x: String? -> binding.sourceAmountSourceCurrency.setText(x) }
        mViewModel!!.sourceCode().observe(requireActivity()) { x: String? -> binding.sourceCurrencyOne.text = x }
        mViewModel!!.destAmountText().observe(requireActivity()) { text: String? ->
            val oldText = binding.destAmountDestCurrency.text?.toString()
            if (text != oldText) {
                binding.destAmountDestCurrency.setText(text)
            }
        }
        mViewModel!!.destCode().observe(requireActivity()) { x: String? -> binding.destCurrencyMany.text = x }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    private fun refreshRate() {
        scope.launch {
            currencyInfoRepository.getCurrencyRate(mViewModel!!.sourceCode().value!!, mViewModel!!.destCode().value!!)
                .catch {
                    CrashesHelper.logError(it, "CurrencyTransferDialogFragment.refreshRate")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Error while getting rate for ${mViewModel!!.sourceCode().value}", Toast.LENGTH_LONG).show()
                    }
                }
                .collect {
                    if (it != null)
                        mViewModel?.updateRate(it.rate)
                    else
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Rate for ${mViewModel!!.sourceCode().value} not found", Toast.LENGTH_LONG).show()
                        }
                }
        }
    }

    private fun setupView() {
        RxTextView.textChanges(binding.destAmountSourceCurrency)
            .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
            .distinctUntilChanged()
            .doOnNext { value: String? -> mViewModel!!.updateRate(value) }
            .subscribe()
        RxTextView.textChanges(binding.destAmountDestCurrency)
            .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
            .distinctUntilChanged()
            .doOnNext { value: String? -> mViewModel!!.updateAmount(value) }
            .subscribe()
        RxView.clickEvents(binding.refreshButton).doOnNext { refreshRate() }.subscribe()
    }

    companion object {
        private val ARG_AMOUNT = CurrencyTransferDialogFragment::class.java.simpleName + ".AMOUNT"
        private val ARG_SOURCE_CURRENCY = CurrencyTransferDialogFragment::class.java.simpleName + ".SOURCE_CURRENCY"
        private val ARG_DEST_CURRENCY = CurrencyTransferDialogFragment::class.java.simpleName + ".DEST_CURRENCY"

        fun transfer(fragmentManager: FragmentManager?, amount: BigDecimal?,
                     sourceCurrencyId: Int, destCurrencyId: Int): Maybe<BigDecimal?> {
            return Maybe.create { source: MaybeEmitter<BigDecimal?> ->
                val fragment = CurrencyTransferDialogFragment()
                val args = Bundle()
                args.putSerializable(ARG_AMOUNT, amount)
                args.putInt(ARG_SOURCE_CURRENCY, sourceCurrencyId)
                args.putInt(ARG_DEST_CURRENCY, destCurrencyId)
                fragment.arguments = args
                fragment.show(fragmentManager!!, "CurrencyTransferDialogFragment")
                fragment.setOnCurrencyTransferDialogListener { result: BigDecimal? ->
                    if (result != null) {
                        source.onSuccess(result)
                    } else {
                        source.onError(Exception())
                    }
                }
            }
        }
    }
}
