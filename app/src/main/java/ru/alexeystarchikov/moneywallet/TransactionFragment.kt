package ru.alexeystarchikov.moneywallet

import android.Manifest
import android.app.Activity
import android.content.DialogInterface
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentTransaction
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.commit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.databinding.FragmentTransactionBinding
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.ReceiptInfo
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.parseReceipt
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.helpers.startScanQrCode
import ru.alexeystarchikov.moneywallet.map.LocationSelectionDialogFragmentBase
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.preferences.SettingsActivity
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.ShortcutsHelper
import ru.alexeystarchikov.moneywallet.services.ReceiptInfoService
import ru.alexeystarchikov.moneywallet.services.retry
import ru.alexeystarchikov.moneywallet.viewModels.TransactionEditViewModel
import java.math.BigDecimal
import java.util.Date
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class TransactionFragment : FragmentBase(), MenuProvider {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var locationObserver: LocationObserver

    @Inject
    lateinit var applicationPreferenceAccessor: ApplicationPreferenceAccessor

    @Inject
    lateinit var transactionPreferenceAccessor: TransactionPreferenceAccessor

    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    private val viewModel: TransactionEditViewModel by activityViewModels()

    private var optionsMenu: Menu? = null
    private var hasChanged = false
    private val locationPermissionObserver =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions())
        { allow ->
            if (allow.values.all { it }) {
                val value = viewModel.canTrackLocation().value
                if (value) {
                    lookupForLocation()
                }
            }
        }
    private var _locationJob: Job? = null
    private var _binding: FragmentTransactionBinding? = null
    private val binding get() = _binding!!
    private var mBillingHelper: BillingHelper? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (arguments != null && savedInstanceState == null) {
            val transactionId = requireArguments().getUUID(ARG_TRANSACTION_ID)
            val duplicate = requireArguments().getBoolean(ARG_DUPLICATE, false)
            val schedule = requireArguments().getBoolean(ARG_SCHEDULE, false)
            val scheduleMode = requireArguments().getBoolean(ARG_SCHEDULE_FLAG, false)
            val editAndExecute = requireArguments().getBoolean(ARG_EDIT_AND_EXECUTE, false)
            try {
                viewModel.init(
                    transactionId,
                    duplicate,
                    schedule,
                    scheduleMode,
                    editAndExecute,
                    requireArguments(),
                    transactionPreferenceAccessor.generateTransactionNumber
                )
            } catch (_: NoAccountsException) {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.transaction_editor_no_accounts_title)
                    .setMessage(R.string.transaction_editor_no_accounts_message)
                    .setNeutralButton(R.string.dialog_ok) { _, _ -> requireActivity().onBackPressedDispatcher.onBackPressed() }
                    .show()
            }
            val extras = activity?.intent?.extras
            if (extras != null) {
                if (extras.containsKey(TransactionActivity.EXTRA_RECEIPT_INFO)) {
                    scanSplits(extras.getString(TransactionActivity.EXTRA_RECEIPT_INFO))
                }
                //Initializing shortcut data
                if (ShortcutsHelper.hasData(extras)) {
                    viewModel.initFromTransaction(
                        ShortcutsHelper.bundleToTransaction(extras, database),
                        ShortcutsHelper.bundleToTags(extras)
                    )
                }
            }
        }

        requireActivity().onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    fun onNewIntent(intent: Intent?) = mBillingHelper?.onNewIntent(intent)

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            val confirmCancellation = preferenceAccessor.confirmChangesCancellation
            if (hasChanged && confirmCancellation) {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.transaction_editor_has_changed)
                    .setMessage(R.string.transaction_editor_cancel_changes)
                    .setPositiveButton(
                        R.string.transaction_editor_confirm_cancel
                    ) { _: DialogInterface?, _: Int ->
                        requireActivity().apply {
                            setResult(Activity.RESULT_OK)
                            finish()
                        }
                    }
                    .setNegativeButton(R.string.dialog_no, null)
                    .show()
            } else {
                this.remove()
                activity?.onBackPressedDispatcher?.onBackPressed()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionBinding.inflate(inflater, container, false)
        binding.viewpager.adapter = object : FragmentStateAdapter(requireActivity()) {
            override fun createFragment(position: Int): Fragment {
                when (position) {
                    0 -> return TransactionTransactionFragment.newInstance()
                    1 -> return TransactionSplitsFragment.newInstance()
                    2 -> return TransactionRecurringFragment.newInstance()
                }
                return TransactionTransactionFragment.newInstance()
            }

            override fun getItemCount(): Int {
                return if (viewModel.isScheduledMode) 3 else 2
            }
        }
        TabLayoutMediator(binding.tabs, binding.viewpager) { tab: TabLayout.Tab, position: Int ->
            when (position) {
                0 -> tab.setText(R.string.transaction_text)
                1 -> tab.setText(R.string.splits_text)
                2 -> tab.setText(R.string.recurring_text)
            }
        }.attach()

        binding.transactionEditSave.setOnClickListener { saveTransactionClick() }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launch {
                    viewModel.editMode().collect {
                        activity?.setTitle(if (it) R.string.transaction_edit_title else R.string.transaction_create_title)
                    }
                }
                launch {
                    viewModel.hasChanged().collect { hasChanged = it }
                }
                launch {
                    viewModel.canTrackLocation().collect {
                        if (it) {
                            lookupForLocation()
                        } else {
                            stopLocation()
                        }
                    }
                }
            }
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_transaction, menu)
        menu.findItem(R.id.menu_transaction_scan_qr)?.isVisible = applicationPreferenceAccessor.showQrScanIcon
        optionsMenu = menu

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launch {
                    viewModel.hasLocation().collect {
                        optionsMenu?.findItem(R.id.menu_transaction_remove_location)?.isVisible = it
                    }
                }
                launch {
                    viewModel.canChangeLocation().collect {
                        optionsMenu?.findItem(R.id.menu_transaction_location)?.isVisible = it
                                && (
                                ActivityCompat.checkSelfPermission(
                                    requireContext(),
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                        || ActivityCompat.checkSelfPermission(
                                    requireContext(),
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                )
                    }
                }
                launch {
                    viewModel.changeLocationExistingTransaction()
                        .collect {
                            optionsMenu?.findItem(R.id.set_location_for_existing_transaction)?.isVisible =
                                it
                                        && (
                                        ActivityCompat.checkSelfPermission(
                                            requireContext(),
                                            Manifest.permission.ACCESS_FINE_LOCATION
                                        ) == PackageManager.PERMISSION_GRANTED
                                                || ActivityCompat.checkSelfPermission(
                                            requireContext(),
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        ) == PackageManager.PERMISSION_GRANTED
                                        )
                        }
                }
            }
        }
        optionsMenu?.findItem(R.id.menu_transaction_images)?.isVisible = !viewModel.isScheduledMode
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        when (menuItem.itemId) {
            R.id.menu_transaction_images -> {
                // Some "hack": adding fragment to activity holder
//                requireActivity().addMenuProvider()
                requireActivity().supportFragmentManager.commit {
                    setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                    replace(R.id.fragment_container, TransactionImagesFragment.newInstance())
                    addToBackStack("transaction-images")
                }
                return true
            }

            R.id.menu_transaction_location, R.id.set_location_for_existing_transaction -> {
                val dialog = LocationSelectionDialogFragmentBase.newInstance(
                    viewModel.location?.latitude,
                    viewModel.location?.longitude,
                    viewModel.hasNoFixedLocation()
                )
                dialog.setOnLocationSelectionDialogListener { lat: Double, lon: Double ->
                    viewModel.setManualLocation(lat, lon)
                }
                dialog.show(
                    requireActivity().supportFragmentManager,
                    "LocationSelectionDialog"
                )
            }

            R.id.menu_transaction_remove_location -> if (activity != null) {
                AlertDialog.Builder(requireActivity())
                    .setTitle(R.string.transaction_remove_location)
                    .setMessage(R.string.transaction_remove_location_message)
                    .setNegativeButton(R.string.dialog_cancel, null)
                    .setPositiveButton(R.string.transaction_remove_location) { _: DialogInterface?, _: Int -> viewModel.removeLocation() }
                    .show()
            }

            R.id.menu_transaction_scan_qr -> {
                if (preferenceAccessor.isProVersion) {
                    startScanQrCode(requireActivity())
                } else {
                    AlertDialog.Builder(requireContext())
                        .setTitle(R.string.prefs_purchase_unlock_title)
                        .setMessage(R.string.qrcode_not_available_in_free_version)
                        .setPositiveButton(R.string.dialog_purchase) { _, _ ->
                            mBillingHelper = BillingHelper(requireActivity())
                                .setOnPurchaseListener {
                                    preferenceAccessor.fulfillProVersion(it)
                                    if (it) startScanQrCode(requireActivity())
                                    mBillingHelper = null
                                }
                                .also { it.purchaseProVersion() }
                        }
                        .setNegativeButton(R.string.dialog_no, null)
                        .show()
                }
            }
        }
        return false
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        mBillingHelper?.onActivityResult(requestCode, data)
    }

    override fun onDestroyView() {
        stopLocation()
        _binding = null
        optionsMenu = null
        super.onDestroyView()
    }

    override fun onDestroy() {
        locationPermissionObserver.unregister()
        super.onDestroy()
    }

    fun processQRCodeScanResult(content: String) {
        val receiptInfo = content.parseReceipt()
        if (receiptInfo !is ReceiptInfo.Error) {
            //Transaction
            val sign = if (receiptInfo.type == 1) -1 else 1
            val amount = BigDecimal.valueOf(receiptInfo.amount * sign)
            viewModel.date = receiptInfo.date
            viewModel.amount = amount
            //Splits
            scanSplits(receiptInfo)
        } else {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.qrcode_error)
                .setMessage(receiptInfo.getError(requireContext()))
                .setPositiveButton(R.string.dialog_ok, null)
                .setCancelable(false)
                .show()
        }
    }

    private fun lookupForLocation() {
        if (ActivityCompat.checkSelfPermission(
                requireActivity(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_DENIED
            && ActivityCompat.checkSelfPermission(
                requireActivity(),
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_DENIED
        ) {
            if (ActivityCompat.shouldShowRequestPermissionRationale(
                    requireActivity(),
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
                || ActivityCompat.shouldShowRequestPermissionRationale(
                    requireActivity(),
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            ) {
                AlertDialog.Builder(requireActivity())
                    .setTitle(R.string.dialog_permissions_location_request_title)
                    .setMessage(R.string.dialog_permissions_location_request_message)
                    .setPositiveButton(R.string.dialog_permissions_request) { _: DialogInterface?, _: Int ->
                        locationPermissionObserver.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                    .setNegativeButton(R.string.dialog_permissions_deny, null)
                    .show()
            } else {
                locationPermissionObserver.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
            return
        }

        _locationJob?.cancel()
        _locationJob = viewLifecycleOwner.lifecycleScope.launch {
            locationObserver.locations.filterNotNull().collect {
                viewModel.location = it
            }
        }
    }

    private fun stopLocation() {
        _locationJob?.cancel()
    }

    private fun saveTransactionClick() {
        lifecycleScope.launch {
            viewModel.save(requireActivity())
                .filter { it }
                .collect {
                    activity?.setResult(
                        Activity.RESULT_OK,
                        Intent().apply { putExtra("Changed", hasChanged) })
                    activity?.finish()
                    hasChanged = false
                }
        }
    }

    private fun scanSplits(content: String?) {
        if (content.isNullOrBlank())
            return
        val receiptInfo = content.parseReceipt()
        if (receiptInfo !is ReceiptInfo.Error)
            scanSplits(receiptInfo)
        else {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.qrcode_error)
                .setMessage(receiptInfo.getError(requireContext()))
                .setPositiveButton(R.string.dialog_ok, null)
                .setCancelable(false)
                .show()
        }
    }

    private fun scanSplits(receiptInfo: ReceiptInfo) {
        if (!transactionPreferenceAccessor.fillSplitsFromReceipt)
            return
        val login = transactionPreferenceAccessor.fnsLogin
        val password = transactionPreferenceAccessor.fnsPassword

        if (login.isNullOrEmpty() || password.isNullOrEmpty()) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.receipt_no_fns_login_title)
                .setMessage(R.string.receipt_no_fns_login_message)
                .setPositiveButton(R.string.prefs_trn_scan_receipt_fns_login) { _, _ ->
                    startActivity(Intent(requireContext(), SettingsActivity::class.java).apply {
                        // Deep link mwapp://prefs/transactions_preferences
                        // or navigate to PrefsScreen.TransactionsScreen.route
                        putExtra("navigateTo", "transactions_preferences")
                        putExtra("scrollTo", "fns_login_key")
                    })
                }
                .setNegativeButton(R.string.dialog_cancel, null)
                .show()
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            val svc = ReceiptInfoService()
            val sessionResult = suspend { svc.login(login, password) }.retry(3)
            if (sessionResult is ReceiptInfoService.NetworkResult.Error) {
                receiptError(
                    requireContext().getString(
                        R.string.receipt_error_login,
                        sessionResult.getMessage(requireContext())
                    )
                )
                return@launch
            }

            val sessionId = (sessionResult as ReceiptInfoService.NetworkResult.Success).data
            val ticketResult =
                suspend { svc.getTicket(sessionId, receiptInfo.qr) }.retry(4)
            if (ticketResult is ReceiptInfoService.NetworkResult.Error) {
                receiptError(
                    requireContext().getString(
                        R.string.receipt_error_ticket,
                        ticketResult.getMessage(requireContext())
                    )
                )
                return@launch
            }
            val ticket = (ticketResult as ReceiptInfoService.NetworkResult.Success).data
            if (ticket.isBlank()) {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.receipt_not_found_title)
                    .setMessage(R.string.receipt_not_found_message)
                    .setNeutralButton(R.string.dialog_ok, null)
                    .show()
                return@launch
            }

            val receiptResult =
                suspend { svc.getReceipt(sessionId, ticket) }.retry(4)
            if (receiptResult is ReceiptInfoService.NetworkResult.Error) {
                receiptError(
                    requireContext().getString(
                        R.string.receipt_error_details,
                        receiptResult.getMessage(requireContext())
                    )
                )
                return@launch
            }
            val receipt = (receiptResult as ReceiptInfoService.NetworkResult.Success).data
            if (receipt.items == null) {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.receipt_no_data_title)
                    .setMessage(R.string.receipt_no_data_message)
                    .setNeutralButton(R.string.dialog_ok, null)
                    .show()
                return@launch
            }
            withContext(Dispatchers.Main) {
                viewModel.resetSplits()
                val splits: MutableList<Split> = ArrayList()
                for (item in receiptResult.data.items) {
                    val split = Split()
                    split.amount = BigDecimal.valueOf(item.sum)
                    split.memo = """${item.price} x ${item.quantity}
${item.name}"""
                    splits.add(split)
                }
                viewModel.addSplits(splits)
            }
        }
    }

    private fun receiptError(message: String) {
        lifecycleScope.launch(Dispatchers.Main) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.receipt_error_title)
                .setMessage(message)
                .setNeutralButton(R.string.dialog_ok, null)
                .show()
        }
    }

    companion object {
        private val ARG_TRANSACTION_ID = TransactionFragment::class.java.name + ".TRANSACTION_ID"
        private val ARG_SCHEDULE_FLAG = TransactionFragment::class.java.name + ".SCHEDULE_FLAG"
        private val ARG_DUPLICATE = TransactionFragment::class.java.name + ".DUPLICATE"
        private val ARG_SCHEDULE = TransactionFragment::class.java.name + ".SCHEDULE"
        val ARG_DATE = TransactionFragment::class.java.name + ".DATE"
        val ARG_AMOUNT = TransactionFragment::class.java.name + ".AMOUNT"
        val ARG_ACCOUNT_ID = TransactionFragment::class.java.name + ".ACCOUNT_ID"
        val ARG_RECEIPT_INFO = TransactionFragment::class.java.name + ".RECEIPT_INFO"
        private val ARG_EDIT_AND_EXECUTE =
            TransactionFragment::class.java.name + ".EDIT_AND_EXECUTE"

        fun newInstance(
            transactionId: UUID,
            isScheduled: Boolean,
            duplicate: Boolean,
            scheduleTransaction: Boolean,
            accountId: UUID,
            execute: Boolean,
            date: Date?
        ): TransactionFragment {
            val fragment = TransactionFragment()
            val args = Bundle()
            args.putUUID(ARG_TRANSACTION_ID, transactionId)
            args.putBoolean(ARG_SCHEDULE_FLAG, isScheduled)
            args.putBoolean(ARG_DUPLICATE, duplicate)
            args.putBoolean(ARG_SCHEDULE, scheduleTransaction)
            if (accountId.isNotEmpty()) {
                args.putUUID(ARG_ACCOUNT_ID, accountId)
            }
            args.putBoolean(ARG_EDIT_AND_EXECUTE, execute)
            if (date != null)
                args.putSerializable(ARG_DATE, date)
            fragment.arguments = args
            return fragment
        }

        fun newInstance(
            date: Date?,
            amount: BigDecimal?,
            receiptInfo: String?
        ): TransactionFragment {
            val fragment = TransactionFragment()
            val args = Bundle()
            args.putSerializable(ARG_DATE, date)
            args.putSerializable(ARG_AMOUNT, amount)
            if (!receiptInfo.isNullOrBlank()) {
                args.putString(ARG_RECEIPT_INFO, receiptInfo)
            }
            fragment.arguments = args
            return fragment
        }
    }
}
