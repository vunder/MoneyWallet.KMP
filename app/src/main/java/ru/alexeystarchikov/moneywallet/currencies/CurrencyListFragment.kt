package ru.alexeystarchikov.moneywallet.currencies

import android.content.DialogInterface
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.view.MenuProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.domain.RateUpdateEvent
import ru.alexeystarchikov.moneywallet.currencies.presentation.CurrencyListScreen
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfoRepository
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class CurrencyListFragment : ComposableFragmentBase(), MenuProvider {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var currencyInfoRepository: CurrencyInfoRepository

//    private val mAdapter: CurrencyAdapter by lazy {
//        CurrencyAdapter { currency ->
//            requireActivity().supportFragmentManager.let {
//                CurrencyMenuBottomSheetFragment.newInstance(currency).apply {
//                    onRefreshRate = ::refreshRate
//                    onEdit = ::edit
//                    onDelete = ::delete
//                    onSetAsMain = ::setAsMain
//                    show(it, tag)
//                }
//            }
//        }
//    }

    @Composable
    override fun ComposableContent() {
        val snackbarHostState = remember { SnackbarHostState() }
        val viewModel = hiltViewModel<CurrencyListViewModel>()
        val currencies by viewModel.currencies.collectAsState()

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                FloatingActionButton(onClick = {
                    val intent = CurrencyActivity.newIntent(requireContext(), emptyGuid())
                    startActivity(intent)
                }) {
                    Icon(Icons.Default.Add, "")
                }
            }
        ) { innerPaddings ->
            CurrencyListScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPaddings),
                currencies = currencies
            )
        }

        val rateUpdateEvent by viewModel.rateUpdateEvent.collectAsState()

        when (rateUpdateEvent) {
            is RateUpdateEvent.GettingValue -> {
                val text = stringResource(id = R.string.currency_refreshing_rate)
                LaunchedEffect(true) {
                    snackbarHostState.showSnackbar(
                        text,
                        duration = SnackbarDuration.Indefinite
                    )
                }
            }

            is RateUpdateEvent.Error -> LaunchedEffect(true) {
                snackbarHostState.showSnackbar("Error while getting currency rate\n${(rateUpdateEvent as RateUpdateEvent.Error).message}")
            }
            is RateUpdateEvent.NotFound -> LaunchedEffect(true) {
                snackbarHostState.showSnackbar("Rate for ${(rateUpdateEvent as RateUpdateEvent.NotFound).isoCode} not found")
            }

            is RateUpdateEvent.Updated -> PreferencesHelper.resetDashboard(LocalContext.current)

            else -> snackbarHostState.currentSnackbarData?.dismiss()
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_currency_list, menu)
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        if (menuItem.itemId == R.id.menu_currencies_refresh_rates) {
//            val today = Calendar.getInstance(Locale.getDefault())
//            today.resetTime()
            lifecycleScope.launch {
                val main = mDatabase.currencyRepo.mainCurrency.first()
                val list = mDatabase.currencyDao.observeAll().first().filter { !it.isMain }
                val snackBar = Snackbar.make(
                    requireView(),
                    R.string.currency_refreshing_rates,
                    Snackbar.LENGTH_INDEFINITE
                )
                flowOf(*list.toTypedArray())
//                    .filter {
//                        val currencyRate = mDatabase.currencyRateDao.getLatestCurrencyRate(it.id)
//                        if (currencyRate!!.date != null) {
//                            val calendar = Calendar.getInstance(Locale.getDefault())
//                            calendar.time = currencyRate.date!!
//                            return@filter calendar < today
//                        }
//                        false
//                    }
                    .map { it.isoCode }
                    .flatMapMerge { currencyInfoRepository.getCurrencyRate(it, main.isoCode) }
                    .filter { it != null }
                    .catch { error ->
                        Log.e(TAG, "Update all currencies", error)
                        Toast.makeText(
                            context,
                            "Error while updating currencies rates",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    .onStart {
                        snackBar.show()
                    }
                    .onCompletion {
                        withContext(Dispatchers.Main) {
                            PreferencesHelper.resetDashboard(this@CurrencyListFragment)
                            snackBar.dismiss()
                        }
                    }
                    .collect { rateInfo ->
                        list.firstOrNull { it.isoCode == rateInfo?.code }?.let {
                            val calendar = Calendar.getInstance(Locale.getDefault())
                                .apply { timeInMillis = rateInfo?.updateTime ?: 0 }
                            val rate = CurrencyRate(
                                calendar.time,
                                rateInfo?.rate ?: 1.0,
                                it
                            )
                            mDatabase.currencyRateDao.add(rate)
                            GlobalBus.post(DataChangeNotification("CurrencyRate", rate))
                        }
                    }
            }
            return true
        }
        return false
    }

    private fun delete(currency: Currency) {
        lifecycleScope.launch {
            if (!currency.isMain || currency.id != mDatabase.currencyRepo.mainCurrency.first().id) {
                //Cannot delete currency in case it present in accounts
                val accounts = mDatabase.accountDao.getAccountsWithCurrency(currency.id)

                if (accounts.isNotEmpty()) {
                    val accountNames = accounts.joinToString(", ") { it.name }
                    AlertDialog.Builder(requireContext())
                        .setTitle(
                            String.format(
                                getString(R.string.currency_delete_title),
                                currency.name,
                                currency.isoCode
                            )
                        )
                        .setMessage(
                            String.format(
                                getString(R.string.currency_delete_cannot_delete_because_accounts),
                                accountNames
                            )
                        )
                        .setPositiveButton(R.string.dialog_ok, null)
                        .show()
                } else {
                    AlertDialog.Builder(requireContext())
                        .setTitle(
                            String.format(
                                getString(R.string.currency_delete_title),
                                currency.name,
                                currency.isoCode
                            )
                        )
                        .setMessage(
                            String.format(
                                getString(R.string.currency_delete_title),
                                currency.name,
                                currency.isoCode
                            )
                        )
                        .setNegativeButton(R.string.dialog_no, null)
                        .setPositiveButton(R.string.currency_delete) { _: DialogInterface?, _: Int ->
                            mDatabase.currencyRateDao.removeRates(currency.id)
                            mDatabase.currencyDao.remove(currency)
                            //Clearing "Review" data
                            PreferencesHelper.resetDashboard(this@CurrencyListFragment)
                        }
                        .show()
                }
            } else {
                AlertDialog.Builder(requireContext())
                    .setTitle(
                        String.format(
                            getString(R.string.currency_delete_title),
                            currency.name,
                            currency.isoCode
                        )
                    )
                    .setMessage(R.string.currency_delete_cannot_delete_main)
                    .setPositiveButton(R.string.dialog_ok, null)
                    .show()
            }
        }
    }

    private fun setAsMain(currency: Currency) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.title_activity_currencies)
            .setMessage(getString(R.string.currency_set_as_current_message, currency.name))
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int ->
                lifecycleScope.launch {
                    val allCurrencies = mDatabase.currencyDao.observeAll().first()
                        .filter { !it.isMain && it.id != currency.id }
                    val mainCurrency = mDatabase.currencyRepo.mainCurrency.first()
                    mDatabase.runInTransaction {
                        //New rate for old currency
                        val currencyRate = mDatabase.currencyRateDao.getRateForCurrency(currency.id)
                        var rate = CurrencyRate(
                            Calendar.getInstance(Locale.getDefault()).time,
                            1.0 / currencyRate,
                            mainCurrency
                        )
                        mDatabase.currencyRateDao.removeRates(mainCurrency.id)
                        mDatabase.currencyRateDao.add(rate)
                        //Adding new rates for all other currencies
                        for (c in allCurrencies) {
                            rate = CurrencyRate(
                                Calendar.getInstance(Locale.getDefault()).time,
                                mDatabase.currencyRateDao.getRateForCurrency(c.id) / currencyRate,
                                c
                            )
                            mDatabase.currencyRateDao.removeRates(c.id)
                            mDatabase.currencyRateDao.add(rate)
                        }
                        //New rate for new main currency
                        rate = CurrencyRate(
                            Calendar.getInstance(Locale.getDefault()).time,
                            1.0,
                            currency
                        )
                        mDatabase.currencyRateDao.removeRates(currency.id)
                        mDatabase.currencyRateDao.add(rate)
                        mainCurrency.isMain = false
                        mDatabase.currencyDao.update(mainCurrency)
                        currency.isMain = true
                        mDatabase.currencyDao.update(currency)
                    }
                    //Clearing "Review" data
                    PreferencesHelper.resetDashboard(this@CurrencyListFragment)
                }
            }
            .show()
    }

    companion object {
        private val TAG = CurrencyListFragment::class.java.name
    }
}
