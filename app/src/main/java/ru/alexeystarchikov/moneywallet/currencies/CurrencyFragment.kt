package ru.alexeystarchikov.moneywallet.currencies

import android.os.Bundle
import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.viewModels
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateStatus
import ru.alexeystarchikov.moneywallet.currencies.presentation.CurrencyScreen
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfoRepository
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class CurrencyFragment : ComposableFragmentBase() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var currencyInfoRepository: CurrencyInfoRepository

    private val _viewModel: CurrencyViewModel by viewModels()

    private var rateChanged = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currencyId = arguments?.getUUID(ARG_CURRENCY_ID) ?: emptyGuid()
        requireActivity().setTitle(if (currencyId.isNotEmpty()) R.string.currency_edit_title else R.string.currency_create_title)
        _viewModel.setCurrencyId(currencyId)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(FIELD_RATE_CHANGED, rateChanged)
    }

    @Composable
    override fun ComposableContent() {
        val snackbarHostState = remember { SnackbarHostState() }

        val currencies by _viewModel.currencies.collectAsState()
        val currencyName by _viewModel.currencyName.collectAsState()
        val isoCode by _viewModel.isoCode.collectAsState()
        val suffix by _viewModel.suffix.collectAsState()
        val prefixOrSuffix by _viewModel.prefixOrSuffix.collectAsState()
        val digits by _viewModel.digits.collectAsState()
        val rate by _viewModel.rate.collectAsState()
        val rateUpdateStatus by _viewModel.rateUpdateStatus.collectAsState()
        Log.d("CurrencyFragment", "rateUpdateStatus=$rateUpdateStatus")

        when (rateUpdateStatus) {
            RateUpdateStatus.Updating -> {
                val text = stringResource(id = R.string.currency_refreshing_rate)
                LaunchedEffect(true) {
                    snackbarHostState.showSnackbar(
                        message = text,
                        duration = SnackbarDuration.Indefinite
                    )
                }
            }

            RateUpdateStatus.Updated -> snackbarHostState.currentSnackbarData?.dismiss()
            RateUpdateStatus.RateUpdateError -> {
                LaunchedEffect(true) {
                    snackbarHostState.showSnackbar(
                        message = "Error while getting currency rate",
                        duration = SnackbarDuration.Long
                    )
                }
            }

            RateUpdateStatus.RateNotFoundError -> {
                LaunchedEffect(true) {
                    snackbarHostState.showSnackbar(
                        message = "Rate for $isoCode not found",
                        duration = SnackbarDuration.Long
                    )
                }
            }

            else -> snackbarHostState.currentSnackbarData?.dismiss()
        }

        CurrencyScreen(
            modifier = Modifier.fillMaxSize(),
            snackbarHostState = snackbarHostState,
            currencies = currencies,
            name = currencyName,
            onNameChange = { _viewModel.setCurrencyName(it) },
            isoCode = isoCode,
            onIsoCodeChange = { _viewModel.setIsoCode(it) },
            suffix = suffix,
            onSuffixChange = { _viewModel.setSuffix(it) },
            prefixOrSuffix = prefixOrSuffix,
            onPrefixOrSuffixChange = { _viewModel.setPrefixOrSuffix(it) },
            digits = digits,
            onDigitsChange = { _viewModel.setDigits(it) },
            rate = rate,
            onRateChange = { _viewModel.setRate(it) },
            onRateRefresh = { _viewModel.refreshRate() },
            onSave = {}
        )
    }

//    @SuppressLint("ClickableViewAccessibility")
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

//    private fun saveCurrency() {
//        binding.currencyName.error =
//            if (mCurrency?.name.isNullOrBlank()) getString(R.string.currency_save_error_empty_name) else null
//        binding.currencyIsoCode.error =
//            if (mCurrency?.isoCode.isNullOrBlank()) getString(R.string.currency_save_error_empty_iso_code) else null
//        binding.currencySuffix.error =
//            if (mCurrency?.suffix.isNullOrBlank()) getString(R.string.currency_save_error_empty_suffix) else null
//        if (!mCurrency!!.isValid) return
//        val rateText = binding.currencyExchangeRate.text?.toString() ?: ""
//        var rate: Double
//        try {
//            rate = abs(rateText.toDouble())
//            binding.currencyExchangeRate.error = null
//        } catch (nfe: NumberFormatException) {
//            binding.currencyExchangeRate.error =
//                String.format(getString(R.string.currency_save_error_parse_rate), rateText)
//            return
//        }
//        if (rate == 0.0) {
//            rate = 1.0
//        }
//        if (mCurrency!!.id.isEmpty()) {
//            //Creating new mCurrency
//            mDatabase.currencyDao.add(mCurrency!!)
//            mDatabase.currencyRateDao.add(
//                CurrencyRate(Calendar.getInstance(Locale.getDefault()).time, rate, mCurrency)
//            )
//        } else {
//            if (rateChanged) {
//                mDatabase.currencyRateDao.add(
//                    CurrencyRate(Calendar.getInstance(Locale.getDefault()).time, rate, mCurrency)
//                )
//            }
//            mDatabase.currencyDao.update(mCurrency!!)
//        }
//        activity?.onBackPressedDispatcher?.onBackPressed()
//    }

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
