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
            onSave = {
                if (_viewModel.trySaveCurrency())
                    activity?.onBackPressedDispatcher?.onBackPressed()
            }
        )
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
