package ru.alexeystarchikov.moneywallet.currencies

import android.annotation.SuppressLint
import android.os.Bundle
import android.text.InputFilter
import android.text.InputFilter.AllCaps
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.presentation.CurrencyScreen
import ru.alexeystarchikov.moneywallet.databinding.FragmentCurrencyBinding
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfo
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfoRepository
import java.util.*
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

@AndroidEntryPoint
class CurrencyFragment : ComposableFragmentBase() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var currencyInfoRepository: CurrencyInfoRepository

    private var mCurrency: Currency? = null
    private var rateChanged = false
    private var _binding: FragmentCurrencyBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currencyId = arguments?.getUUID(ARG_CURRENCY_ID) ?: emptyGuid()
        mCurrency = if (currencyId.isNotEmpty()) mDatabase.currencyDao[currencyId] else Currency()
        requireActivity().setTitle(if (mCurrency!!.id.isNotEmpty()) R.string.currency_edit_title else R.string.currency_create_title)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(FIELD_RATE_CHANGED, rateChanged)
    }

    @Composable
    override fun ComposableContent() {
        val viewModel = hiltViewModel<CurrencyViewModel>()
        val currencyName by viewModel.currencyName.collectAsState()
        val isoCode by viewModel.isoCode.collectAsState()
        val suffix by viewModel.suffix.collectAsState()
        val prefixOrSuffix by viewModel.prefixOrSuffix.collectAsState()
        val digits by viewModel.digits.collectAsState()
        val rate by viewModel.rate.collectAsState()

        CurrencyScreen(
            modifier = Modifier.fillMaxSize(),
            name = currencyName,
            onNameChange = { viewModel.setCurrencyName(it) },
            isoCode = isoCode,
            onIsoCodeChange = { viewModel.setIsoCode(it) },
            suffix = suffix,
            onSuffixChange = { viewModel.setSuffix(it) },
            prefixOrSuffix = prefixOrSuffix,
            onPrefixOrSuffixChange = { viewModel.setPrefixOrSuffix(it) },
            digits = digits,
            onDigitsChange = { viewModel.setDigits(it) },
            rate = rate,
            onRateChange = { viewModel.setRate(it) },
            onRateRefresh = { viewModel.refreshRate() },
            onSave = {}
        )
    }

    @SuppressLint("ClickableViewAccessibility")
//    override fun onCreateView(
//        inflater: LayoutInflater, container: ViewGroup?,
//        savedInstanceState: Bundle?
//    ): View {
//        // Inflate the layout for this fragment
//        _binding = FragmentCurrencyBinding.inflate(inflater, container, false)
//
//        binding.currencySuffixOrPrefix.setOnCheckedChangeListener { _, isChecked ->
//            suffixOrPrefixChanged(isChecked)
//        }
//        binding.currencyDigits.onItemSelectedListener =
//            object : AdapterView.OnItemSelectedListener {
//                override fun onItemSelected(
//                    parent: AdapterView<*>?,
//                    view: View?,
//                    position: Int,
//                    id: Long
//                ) =
//                    digitsChanged(position)
//
//                override fun onNothingSelected(parent: AdapterView<*>?) {
//                }
//            }
//        binding.floatingActionButton.setOnClickListener { saveCurrency() }
//        binding.currencyExchangeRate.setOnTouchListener { v, event -> rateTouch(v, event) }
//
//        binding.currencyName.setText(mCurrency!!.name)
//        binding.currencyName.setOnItemClickListener { parent: AdapterView<*>, _: View?, position: Int, _: Long ->
//            val itemObject = parent.getItemAtPosition(position)
//            if (itemObject is CurrencyInfo) {
//                binding.currencyName.setText(itemObject.name)
//                binding.currencyIsoCode.setText(itemObject.code)
//                binding.currencySuffix.setText(itemObject.suffix)
//            }
//        }
//        binding.currencyIsoCode.onItemClickListener = binding.currencyName.onItemClickListener
//        binding.currencyIsoCode.setText(mCurrency!!.isoCode)
//        binding.currencyIsoCode.filters = arrayOf<InputFilter>(AllCaps())
//        lifecycleScope.launch {
//            currencyInfoRepository.getCurrencyList()
//                .catch {
//                    if (it !is CancellationException) {
//                        CrashesHelper.logError(it, "CurrencyFragment.getCurrencyList")
//                        withContext(Dispatchers.Main) {
//                            Toast.makeText(
//                                context,
//                                "Error while getting list of currencies",
//                                Toast.LENGTH_LONG
//                            ).show()
//                        }
//                    }
//                }
//                .collect {
//                    withContext(Dispatchers.Main) {
//                        binding.currencyName.setAdapter(
//                            CurrencyArrayAdapter(
//                                requireActivity(),
//                                R.layout.list_item_currency_adapter_name,
//                                it
//                            ) { c: CurrencyInfo -> c.name })
//                        binding.currencyIsoCode.setAdapter(
//                            CurrencyArrayAdapter(
//                                requireActivity(),
//                                R.layout.list_item_currency_adapter_iso_code,
//                                it
//                            ) { c: CurrencyInfo -> c.code })
//                    }
//                }
//        }
//        binding.currencySuffix.setText(mCurrency!!.suffix)
//        binding.currencySuffixOrPrefix.setText(R.string.currency_use_suffix)
//        binding.currencySuffixOrPrefix.isChecked = mCurrency!!.isPrefix
//        val adapter = ArrayAdapter.createFromResource(
//            requireContext(),
//            R.array.currency_digits_values, android.R.layout.simple_spinner_item
//        )
//        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
//        binding.currencyDigits.adapter = adapter
//        binding.currencyDigits.setSelection(
//            max(
//                0, when (mCurrency!!.digits) {
//                    6 -> 3
//                    8 -> 4
//                    else -> mCurrency!!.digits - 1
//                }
//            )
//        )
//        val currentRate: Double
//        val model = mDatabase.currencyRateDao[mCurrency!!.id]
//        currentRate = model?.rate ?: 1.0
//        val multiplier = 10.0.pow(max(mCurrency!!.digits, 1) * 2)
//        binding.currencyExchangeRate.setText(((currentRate * multiplier).roundToInt() / multiplier).toString())
//        //Resetting initial state
//        rateChanged = savedInstanceState?.getBoolean(FIELD_RATE_CHANGED, false) ?: false
//
//        return binding.root
//    }

//    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
//        super.onViewCreated(view, savedInstanceState)
//
//        viewLifecycleOwner.lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.STARTED) {
//                binding.currencyName.textChangesFlow()
//                    .collectLatest { mCurrency?.name = it }
//            }
//        }
//        lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.STARTED) {
//                binding.currencyIsoCode.textChangesFlow()
//                    .collectLatest { mCurrency?.isoCode = it }
//            }
//        }
//        lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.STARTED) {
//                binding.currencySuffix.textChangesFlow()
//                    .collectLatest { mCurrency?.suffix = it }
//            }
//        }
//        lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.STARTED) {
//                binding.currencyExchangeRate.textChangesFlow().collectLatest { rateChanged(it) }
//            }
//        }
//    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun rateTouch(v: View, motionEvent: MotionEvent): Boolean {
//                final int DRAWABLE_LEFT = 0;
//                final int DRAWABLE_TOP = 1;
        val DRAWABLE_RIGHT = 2
        //                final int DRAWABLE_BOTTOM = 3;
        val drawables = binding.currencyExchangeRate.compoundDrawables
        return if (!mCurrency?.isoCode.isNullOrBlank() && !mCurrency!!.isMain && drawables.isNotEmpty() && motionEvent.action == MotionEvent.ACTION_UP) {
            if (motionEvent.x >= binding.currencyExchangeRate.width - (drawables[DRAWABLE_RIGHT]?.bounds?.width()
                    ?: 0)
            ) {
                lifecycleScope.launch {
                    val main = mDatabase.currencyRepo.mainCurrency.first()
                    val snackBar = Snackbar.make(
                        requireView(),
                        R.string.currency_refreshing_rate,
                        Snackbar.LENGTH_INDEFINITE
                    )
                    currencyInfoRepository.getCurrencyRate(mCurrency!!.isoCode, main.isoCode)
                        .catch {
                            CrashesHelper.logError(it, "CurrencyFragment.rateTouch")
                            withContext(Dispatchers.Main) {
                                Toast.makeText(
                                    context,
                                    "Error while getting currency rate",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                        .onStart { snackBar.show() }
                        .onCompletion { snackBar.dismiss() }
                        .collect {
                            val multiplier = 10.0.pow(max(mCurrency!!.digits, 1) * 2)
                            withContext(Dispatchers.Main) {
                                if (it == null || it.code.isBlank()) {
                                    Toast.makeText(
                                        context,
                                        "Rate for ${mCurrency!!.isoCode} not found",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } else {
                                    binding.currencyExchangeRate.setText(((it.rate * multiplier).roundToInt() / multiplier).toString())
                                }
                            }
                        }
                }
                true
            } else {
                v.performClick()
            }
        } else false
    }

    private fun saveCurrency() {
        binding.currencyName.error =
            if (mCurrency?.name.isNullOrBlank()) getString(R.string.currency_save_error_empty_name) else null
        binding.currencyIsoCode.error =
            if (mCurrency?.isoCode.isNullOrBlank()) getString(R.string.currency_save_error_empty_iso_code) else null
        binding.currencySuffix.error =
            if (mCurrency?.suffix.isNullOrBlank()) getString(R.string.currency_save_error_empty_suffix) else null
        if (!mCurrency!!.isValid) return
        val rateText = binding.currencyExchangeRate.text?.toString() ?: ""
        var rate: Double
        try {
            rate = abs(rateText.toDouble())
            binding.currencyExchangeRate.error = null
        } catch (nfe: NumberFormatException) {
            binding.currencyExchangeRate.error =
                String.format(getString(R.string.currency_save_error_parse_rate), rateText)
            return
        }
        if (rate == 0.0) {
            rate = 1.0
        }
        if (mCurrency!!.id.isEmpty()) {
            //Creating new mCurrency
            mDatabase.currencyDao.add(mCurrency!!)
            mDatabase.currencyRateDao.add(
                CurrencyRate(Calendar.getInstance(Locale.getDefault()).time, rate, mCurrency)
            )
        } else {
            if (rateChanged) {
                mDatabase.currencyRateDao.add(
                    CurrencyRate(Calendar.getInstance(Locale.getDefault()).time, rate, mCurrency)
                )
            }
            mDatabase.currencyDao.update(mCurrency!!)
        }
        activity?.onBackPressedDispatcher?.onBackPressed()
    }

    companion object {
        private const val ARG_CURRENCY_ID = "CURRENCY_ID"
        private const val FIELD_RATE_CHANGED = "RATE_CHANGED"

        fun newInstance(currencyId: UUID): CurrencyFragment =
            CurrencyFragment().apply {
                arguments = Bundle().apply {
                    putUUID(ARG_CURRENCY_ID, currencyId)
                }
            }
    }
}
