package ru.alexeystarchikov.moneywallet.currencies

import android.content.DialogInterface
import android.os.Bundle
import android.util.Log
import android.view.*
import android.view.ContextMenu.ContextMenuInfo
import android.view.View.OnCreateContextMenuListener
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.currencies.CurrencyActivity.Companion.newIntent
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.ListItemCurrencyBinding
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfoRepository
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import kotlin.math.max

class CurrencyListFragment : Fragment() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var currencyInfoRepository: CurrencyInfoRepository

    private var mAdapter: CurrencyAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        setHasOptionsMenu(true)
        val view = inflater.inflate(R.layout.fragment_currency_list, container, false)
        updateUI(view)
        view.findViewById<View>(R.id.floatingActionButton).setOnClickListener {
            val intent = newIntent(context, 0)
            startActivity(intent)
        }
        return view
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        super.onCreateOptionsMenu(menu, inflater)
        inflater.inflate(R.menu.menu_currency_list, menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (context == null) return super.onOptionsItemSelected(item)

        if (item.itemId == R.id.menu_currencies_refresh_rates) {
            val main = mDatabase.currencyDao.mainCurrency
//            val today = Calendar.getInstance(Locale.getDefault())
//            today.resetTime()
            val list = mDatabase.currencyDao.all
            lifecycleScope.launch {
                val snackBar = Snackbar.make(
                    requireView(),
                    R.string.currency_refreshing_rates,
                    Snackbar.LENGTH_INDEFINITE
                )
                flowOf(*list.toTypedArray())
                    .filter { !it.isMain }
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
                    .flatMapMerge { currencyInfoRepository.getCurrencyRate(it, main!!.isoCode) }
                    .filter { it != null }
                    .catch { error ->
                        Log.e(TAG, "Update all currencies", error)
                        Toast.makeText(
                            context,
                            "Error while updating currencies rates",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    .onStart { snackBar.show() }
                    .onCompletion {
                        withContext(Dispatchers.Main) {
                            mAdapter!!.notifyDataSetChanged()
                            PreferencesHelper.resetDashboard(this@CurrencyListFragment)
                            snackBar.dismiss()
                        }
                    }
                    .collect { rateInfo ->
                        list.firstOrNull { it.isoCode == rateInfo?.code }?.let {
                            val calendar = Calendar.getInstance(Locale.getDefault())
                                .apply { timeInMillis = rateInfo?.updateTime ?: 0 }
                            mDatabase.currencyRateDao.add(
                                CurrencyRate(
                                    calendar.time,
                                    rateInfo?.rate ?: 1.0,
                                    it
                                )
                            )
                        }
                    }
            }
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        val position: Int = try {
            mAdapter!!.position
        } catch (e: Exception) {
            Log.d(TAG, e.localizedMessage, e)
            return super.onContextItemSelected(item)
        }
        val currency = mAdapter!!.currencies[position]
        when (item.itemId) {
            R.id.currency_item_menu_edit -> {
                val intent = newIntent(context, currency.id)
                startActivity(intent)
                return true
            }
            R.id.currency_item_menu_delete -> {
                if (context == null) {
                    return true
                }
                if (!currency.isMain) {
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
                                PreferencesHelper.resetDashboard(this)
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
                return true
            }
            R.id.currency_item_menu_set_as_current -> {
                if (context == null) {
                    return true
                }
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.title_activity_currencies)
                    .setMessage(
                        String.format(
                            getString(R.string.currency_set_as_current_message),
                            currency.name
                        )
                    )
                    .setNegativeButton(R.string.dialog_cancel, null)
                    .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int ->
                        val mainCurrency = mDatabase.currencyDao.mainCurrency
                        //New rate for old currency
                        val currencyRate = mDatabase.currencyRateDao.getRateForCurrency(currency.id)
                        var rate = CurrencyRate(
                            Calendar.getInstance(Locale.getDefault()).time,
                            1.0 / currencyRate,
                            mainCurrency
                        )
                        mDatabase.currencyRateDao.delete(
                            mDatabase.currencyRateDao.getForCurrency(
                                mainCurrency!!.id
                            )
                        )
                        mDatabase.currencyRateDao.add(rate)
                        //Adding new rates for all other currencies
                        for (c in mDatabase.currencyDao.all) {
                            if (c.id != mainCurrency.id && c.id != currency.id) {
                                rate = CurrencyRate(
                                    Calendar.getInstance(Locale.getDefault()).time,
                                    mDatabase.currencyRateDao.getRateForCurrency(c.id) / currencyRate,
                                    c
                                )
                                mDatabase.currencyRateDao.delete(
                                    mDatabase.currencyRateDao.getForCurrency(
                                        c.id
                                    )
                                )
                                mDatabase.currencyRateDao.add(rate)
                            }
                        }
                        //New rate for new main currency
                        rate = CurrencyRate(
                            Calendar.getInstance(Locale.getDefault()).time,
                            1.0,
                            currency
                        )
                        mDatabase.currencyRateDao.delete(
                            mDatabase.currencyRateDao.getForCurrency(
                                currency.id
                            )
                        )
                        mDatabase.currencyRateDao.add(rate)
                        mainCurrency.isMain = false
                        mDatabase.currencyDao.update(mainCurrency)
                        currency.isMain = true
                        mDatabase.currencyDao.update(currency)
                        //Clearing "Review" data
                        PreferencesHelper.resetDashboard(this)
                    }
                    .show()
                return true
            }
            R.id.currency_item_menu_refresh_rate -> {
//                val today = Calendar.getInstance(Locale.getDefault()).apply { resetTime() }
//                val currencyRate = mDatabase.currencyRateDao.getLatestCurrencyRate(currency.id)
//                val calendar = Calendar.getInstance(Locale.getDefault())
//                if (currencyRate!!.date == null) return super.onContextItemSelected(item)
//                calendar.time = currencyRate.date!!
//                if (calendar >= today)
//                    return true

                val main = mDatabase.currencyDao.mainCurrency
                lifecycleScope.launch {
                    val snackBar = Snackbar.make(
                        requireView(),
                        R.string.currency_refreshing_rate,
                        Snackbar.LENGTH_INDEFINITE
                    )
                    currencyInfoRepository.getCurrencyRate(currency.isoCode, main!!.isoCode)
                        .catch {
                            CrashesHelper.logError(
                                it,
                                "CurrencyListFragment.currency_item_menu_refresh_rate"
                            )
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
                            if (it != null) {
                                val currentCalendar = Calendar.getInstance(Locale.getDefault())
                                    .apply { timeInMillis = it.updateTime }
                                val rate = CurrencyRate(currentCalendar.time, it.rate, currency)
                                mDatabase.currencyRateDao.add(rate)
                                withContext(Dispatchers.Main) {
                                    mAdapter!!.notifyItemChanged(position)
                                    PreferencesHelper.resetDashboard(this@CurrencyListFragment)
                                }
                            } else {
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(
                                        context,
                                        "Rate for ${currency.isoCode} not found",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                }
                return true
            }
        }

        return super.onContextItemSelected(item)
    }

    private fun updateUI(view: View?) {
        if (view == null) {
            return
        }
        mAdapter = CurrencyAdapter()
        val recyclerView: RecyclerView = view.findViewById(R.id.currency_recycler_view)
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = mAdapter
        mDatabase.currencyDao.observeAll().removeObservers(viewLifecycleOwner)
        mDatabase.currencyDao.observeAll().observe(
            viewLifecycleOwner,
            { currencies: List<Currency>? -> mAdapter!!.setItems(currencies) })
    }

    private inner class CurrencyHolder(private val binding: ListItemCurrencyBinding) :
        RecyclerView.ViewHolder(binding.root), OnCreateContextMenuListener {
        private var currency: Currency? = null

        fun bind(currency: Currency, currencyRate: CurrencyRate?) {
            this.currency = currency
            binding.currencyName.text = this.currency!!.name
            binding.currencyIsocode.text = this.currency!!.isoCode
            binding.currencyMaincurrency.visibility =
                if (this.currency!!.isMain) View.VISIBLE else View.GONE
            if (!currency.isMain && currencyRate != null) {
                val format = "%.${max(currency.digits, 1) * 2}f"
                binding.currencyRate.text = String.format(
                    Locale.getDefault(),
                    format,
                    currencyRate.rate
                )
                if (currencyRate.date != null) binding.currencyUpdateDate.text =
                    SimpleDateFormat.getDateInstance().format(currencyRate.date!!)
            } else {
                binding.currencyRate.text = null
                binding.currencyUpdateDate.text = null
            }
        }

        override fun onCreateContextMenu(
            contextMenu: ContextMenu?,
            view: View?,
            contextMenuInfo: ContextMenuInfo?
        ) {
            if (activity != null) {
                val inflater = activity!!.menuInflater
                inflater.inflate(R.menu.context_menu_currency_item, contextMenu)
                contextMenu?.findItem(R.id.currency_item_menu_set_as_current)?.isVisible =
                    !currency!!.isMain
                contextMenu?.findItem(R.id.currency_item_menu_refresh_rate)?.isVisible =
                    !currency!!.isMain
            }
        }

        init {
            itemView.setOnCreateContextMenuListener(this)
        }
    }

    private inner class CurrencyAdapter : RecyclerView.Adapter<CurrencyHolder>() {
        val currencies: MutableList<Currency> = ArrayList()
        var position = 0

        override fun getItemCount(): Int {
            return currencies.size
        }

        override fun onBindViewHolder(holder: CurrencyHolder, position: Int) {
            val currency = currencies[position]
            val rate = mDatabase.currencyRateDao[currency.id]
            holder.bind(currency, rate)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CurrencyHolder {
            val layoutInflater = LayoutInflater.from(context)
            val viewHolder =
                CurrencyHolder(ListItemCurrencyBinding.inflate(layoutInflater, parent, false))
            viewHolder.itemView.setOnLongClickListener {
                position = viewHolder.bindingAdapterPosition
                false
            }
            return viewHolder
        }

        fun setItems(currencies: List<Currency>?) {
            this.currencies.clear()
            this.currencies.addAll(currencies!!)
            notifyDataSetChanged()
        }
    }

    companion object {
        private val TAG = CurrencyListFragment::class.java.name
    }
}
