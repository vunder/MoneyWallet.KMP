package ru.alexeystarchikov.moneywallet

import android.Manifest
import android.app.Activity
import android.content.DialogInterface
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.view.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dialogs.LocationSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.preferences.ShortcutsHelper
import ru.alexeystarchikov.moneywallet.services.ReceiptInfoService
import ru.alexeystarchikov.moneywallet.viewModels.TransactionEditViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ViewModelFactory
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.databinding.FragmentTransactionBinding
import ru.alexeystarchikov.moneywallet.domain.repository.LocationRepository
import ru.alexeystarchikov.moneywallet.domain.usecase.SelectMobileServiceType
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.preferences.SettingsActivity
import ru.alexeystarchikov.moneywallet.services.retry
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class TransactionFragment : Fragment(), OnBackPressed {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var locationRepository: LocationRepository

    @Inject
    lateinit var selectMobileServiceType: SelectMobileServiceType

    private var locationObserver: LocationObserver? = null
    private var optionsMenu: Menu? = null
    private var hasChanged = false
    private var forceClosure = false
    private var viewModel: TransactionEditViewModel? = null
    private lateinit var scanObserver: ScannerHelper.ScanQRCodeLifecycleObserver
    private val locationPermissionObserver =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions())
        { allow ->
            if (allow.values.all { it }) {
                val value = viewModel!!.canTrackLocation().value
                if (value == true) {
                    lookupForLocation()
                }
            }
        }
    private var _binding: FragmentTransactionBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        forceClosure = false
        (requireActivity().application as App).appComponent.inject(this)
        if (viewModelFactory is ViewModelFactory) {
            (viewModelFactory as ViewModelFactory).clear()
        }
        viewModel = ViewModelProvider(
            requireActivity(),
            viewModelFactory
        ).get(TransactionEditViewModel::class.java)
        if (arguments != null && savedInstanceState == null) {
            val transactionId = requireArguments().getInt(ARG_TRANSACTION_ID, 0)
            val duplicate = requireArguments().getBoolean(ARG_DUPLICATE, false)
            val scheduleMode = requireArguments().getBoolean(ARG_SCHEDULE_FLAG, false)
            val editAndExecute = requireArguments().getBoolean(ARG_EDIT_AND_EXECUTE, false)
            viewModel!!.init(
                transactionId,
                duplicate,
                scheduleMode,
                editAndExecute,
                requireArguments()
            )
            val extras = activity?.intent?.extras
            if (extras != null) {
                if (extras.containsKey(TransactionActivity.EXTRA_RECEIPT_INFO)) {
                    scanSplits(extras.getString(TransactionActivity.EXTRA_RECEIPT_INFO))
                }
                //Initializing shortcut data
                if (ShortcutsHelper.hasData(extras)) {
                    viewModel!!.initFromTransaction(
                        ShortcutsHelper.bundleToTransaction(extras),
                        ShortcutsHelper.bundleToTags(extras)
                    )
                }
            }
        }
        scanObserver = ScannerHelper.ScanQRCodeLifecycleObserver(
            requireActivity().activityResultRegistry,
            { result -> processQRCodeScanResult(result.resultCode, result.data) },
            selectMobileServiceType
        )
        lifecycle.addObserver(scanObserver)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        setHasOptionsMenu(true)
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
                return if (viewModel!!.isScheduledMode) 3 else 2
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
        if (savedInstanceState == null && activity?.intent?.dataString == "SCAN_QR_CODE") {
            // Starting from "Scan QR Code" shortcut
            scanObserver.scan()
        }
        viewModel!!.editMode().observe(viewLifecycleOwner, {
            activity?.setTitle(if (it) R.string.transaction_edit_title else R.string.transaction_create_title)
        })
        viewModel!!.hasChanged().observe(viewLifecycleOwner, { flag: Boolean -> hasChanged = flag })
        viewModel!!.canTrackLocation().observe(viewLifecycleOwner, { trackLocation: Boolean ->
            if (trackLocation) {
                lookupForLocation()
            } else {
                stopLocation()
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onDestroy() {
        super.onDestroy()
        locationPermissionObserver.unregister()
    }

    private fun lookupForLocation() {
        if (activity != null) {
            if (ActivityCompat.checkSelfPermission(
                    requireActivity(),
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_DENIED || ActivityCompat.checkSelfPermission(
                    requireActivity(),
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_DENIED
            ) {
                if (ActivityCompat.shouldShowRequestPermissionRationale(
                        requireActivity(),
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) || ActivityCompat.shouldShowRequestPermissionRationale(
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
            if (locationObserver == null) {
                locationRepository.getAvailableObserver(requireActivity())
                    .subscribe({
                        locationObserver = it
                        locationObserver?.observe(viewLifecycleOwner, mLocationObserverOwner)
                    }, {
                        locationObserver = null
                        CrashesHelper.logError(
                            it,
                            "TransactionFragment.locationRepository.getAvailableObserver"
                        )
                        AlertDialog.Builder(requireActivity())
                            .setTitle(R.string.transaction_set_location)
                            .setMessage(
                                getString(
                                    R.string.mobile_services_select_error,
                                    getString(R.string.transaction_set_location)
                                )
                            )
                            .setPositiveButton(R.string.dialog_ok, null)
                            .show()
                    })
            } else {
                locationObserver?.removeObserver(mLocationObserverOwner)
                locationObserver?.observe(viewLifecycleOwner, mLocationObserverOwner)
            }
        }
    }

    private fun stopLocation() {
        locationObserver?.removeObserver(mLocationObserverOwner)
    }

    private val mLocationObserverOwner: Observer<Location> =
        Observer { location -> viewModel?.location = location }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_transaction, menu)
        optionsMenu = menu
        viewModel!!.hasLocation().removeObservers(this)
        viewModel!!.hasLocation().observe(
            this,
            { flag: Boolean? ->
                optionsMenu!!.findItem(R.id.menu_transaction_remove_location).isVisible = flag!!
            })
        viewModel!!.canChangeLocation().removeObservers(this)
        viewModel!!.canChangeLocation().observe(this, { flag: Boolean? ->
            optionsMenu!!.findItem(R.id.menu_transaction_location).isVisible = flag!!
                    && context?.let {
                ActivityCompat.checkSelfPermission(
                    it,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            } == PackageManager.PERMISSION_GRANTED
        })
        optionsMenu!!.findItem(R.id.menu_transaction_images).isVisible =
            !viewModel!!.isScheduledMode
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.menu_transaction_images -> {
                activity?.startActivity(TransactionImagesActivity.newIntent(requireContext()))
                return true
            }
            R.id.menu_transaction_location -> if (activity != null) {
                selectMobileServiceType(SelectMobileServiceType.Case.Map)
                    .toSingle()
                    .subscribe({
                        val dialog = LocationSelectionDialogFragment.newInstance(
                            it,
                            viewModel?.location?.latitude,
                            viewModel?.location?.longitude,
                            viewModel?.hasNoFixedLocation() ?: true
                        )
                        dialog.setOnLocationSelectionDialogListener { lat: Double, lon: Double ->
                            viewModel?.setManualLocation(
                                lat,
                                lon
                            )
                        }
                        dialog.show(
                            requireActivity().supportFragmentManager,
                            "LocationSelectionDialog"
                        )
                    }, {
                        val dialog = LocationSelectionDialogFragment.newInstance(null)
                        dialog.show(
                            requireActivity().supportFragmentManager,
                            "LocationSelectionDialog"
                        )
                    })
            }
            R.id.menu_transaction_remove_location -> if (activity != null) {
                AlertDialog.Builder(requireActivity())
                    .setTitle(R.string.transaction_remove_location)
                    .setMessage(R.string.transaction_remove_location_message)
                    .setNegativeButton(R.string.dialog_cancel, null)
                    .setPositiveButton(R.string.transaction_remove_location) { _: DialogInterface?, _: Int -> viewModel?.removeLocation() }
                    .show()
            }
            R.id.menu_transaction_scan_qr -> scanObserver.scan()
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onBackPressed(): Boolean {
        if (forceClosure) return true
        val activity = activity ?: return true
        val confirmCancellation = PreferenceManager.getDefaultSharedPreferences(activity)
            .getBoolean(
                PreferencesHelper.TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION,
                true
            )
        if (hasChanged && confirmCancellation) {
            AlertDialog.Builder(activity)
                .setTitle(R.string.transaction_editor_has_changed)
                .setMessage(R.string.transaction_editor_cancel_changes)
                .setPositiveButton(
                    R.string.transaction_editor_confirm_cancel
                ) { _: DialogInterface?, _: Int ->
                    forceClosure = true
                    activity.setResult(Activity.RESULT_OK)
                    activity.finish()
                }
                .setNegativeButton(R.string.dialog_no, null)
                .show()
            return false
        }
        return true
    }

    private fun saveTransactionClick() {
        if (activity == null) return
        viewModel?.save()?.filter { x: Boolean? -> x!! }?.doOnSuccess {
            activity?.setResult(
                Activity.RESULT_OK,
                Intent().apply { putExtra("Changed", hasChanged) })
            activity?.finish()
            hasChanged = false
        }?.subscribe()
    }

    private fun processQRCodeScanResult(resultCode: Int, data: Intent?) {
        if (resultCode == Activity.RESULT_OK && data != null) {
            val format = data.getStringExtra("SCAN_RESULT_FORMAT")
            if (!format.isNullOrBlank() && format.uppercase(Locale.getDefault())
                    .compareTo("QR_CODE") == 0
            ) {
                val scanResult = data.getStringExtra("SCAN_RESULT")
                if (scanResult != null) {
                    val content = scanResult.trim { it <= ' ' }.replace("\u0000", "")
                    val receiptInfo = content.parseReceipt()
                    if (!receiptInfo.hasError()) {
                        //Transaction
                        val sign = if (receiptInfo.type == 1) -1 else 1
                        val amount = BigDecimal.valueOf(receiptInfo.amount * sign)
                        viewModel!!.date = receiptInfo.date
                        viewModel!!.amount = amount
                        //Splits
                        scanSplits(receiptInfo)
                    } else {
                        AlertDialog.Builder(requireContext())
                            .setTitle(R.string.qrcode_error)
                            .setMessage(receiptInfo.getError(requireContext()))
                            .setPositiveButton(R.string.dialog_ok, null)
                            .show()
                    }
                }
            }
        }
    }

    private fun scanSplits(content: String?) {
        if (content.isNullOrBlank())
            return
        val receiptInfo = content.parseReceipt()
        if (!receiptInfo.hasError())
            scanSplits(receiptInfo)
        else {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.qrcode_error)
                .setMessage(receiptInfo.getError(requireContext()))
                .setPositiveButton(R.string.dialog_ok, null)
                .show()
        }
    }

    private fun scanSplits(receiptInfo: ReceiptInfo) {
        if (!PreferencesHelper.isFnsEnabled(requireContext()))
            return
        val login = PreferencesHelper.getFnsLogin(context)
        val password = PreferencesHelper.getFnsPassword(context)

        if (login.isBlank() || password.isBlank()) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.receipt_no_fns_login_title)
                .setMessage(R.string.receipt_no_fns_login_message)
                .setPositiveButton(R.string.prefs_trn_scan_receipt_fns_login) { _, _ ->
                    startActivity(Intent(requireContext(), SettingsActivity::class.java).apply {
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
            if (sessionResult !is ReceiptInfoService.NetworkResult.Success) {
                receiptError(
                    requireContext().getString(
                        R.string.receipt_error_login,
                        sessionResult.error?.message
                    )
                )
                return@launch
            }
            if (sessionResult.data?.isBlank() == true)
                return@launch

            val ticketResult =
                suspend { svc.getTicket(sessionResult.data!!, receiptInfo.qr) }.retry(4)
            if (ticketResult !is ReceiptInfoService.NetworkResult.Success) {
                receiptError(
                    requireContext().getString(
                        R.string.receipt_error_ticket,
                        ticketResult.error?.message
                    )
                )
                return@launch
            }
            if (ticketResult.data?.isBlank() == true) {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.receipt_not_found_title)
                    .setMessage(R.string.receipt_not_found_message)
                    .setNeutralButton(R.string.dialog_ok, null)
                    .show()
                return@launch
            }

            val receiptResult =
                suspend { svc.getReceipt(sessionResult.data!!, ticketResult.data!!) }.retry(4)
            if (receiptResult !is ReceiptInfoService.NetworkResult.Success) {
                receiptError(
                    requireContext().getString(
                        R.string.receipt_error_details,
                        receiptResult.error?.message
                    )
                )
                return@launch
            }
            if (receiptResult.data?.items == null) {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.receipt_no_data_title)
                    .setMessage(R.string.receipt_no_data_message)
                    .setNeutralButton(R.string.dialog_ok, null)
                    .show()
                return@launch
            }
            withContext(Dispatchers.Main) {
                viewModel?.resetSplits()
                val splits: MutableList<Split> = ArrayList()
                for (item in receiptResult.data.items) {
                    val split = Split()
                    split.amount = BigDecimal.valueOf(item.sum)
                    split.memo = """${item.price} x ${item.quantity}
${item.name}"""
                    splits.add(split)
                }
                viewModel?.addSplits(splits)
            }
        }
    }

    private fun receiptError(message: String) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.receipt_error_title)
            .setMessage(message)
            .setNeutralButton(R.string.dialog_ok, null)
            .show()
    }

    companion object {
        private val ARG_TRANSACTION_ID = TransactionFragment::class.java.name + ".TRANSACTION_ID"
        private val ARG_SCHEDULE_FLAG = TransactionFragment::class.java.name + ".SCHEDULE_FLAG"
        private val ARG_DUPLICATE = TransactionFragment::class.java.name + ".DUPLICATE"
        val ARG_DATE = TransactionFragment::class.java.name + ".DATE"
        val ARG_AMOUNT = TransactionFragment::class.java.name + ".AMOUNT"
        val ARG_ACCOUNT_ID = TransactionFragment::class.java.name + ".ACCOUNT_ID"
        val ARG_RECEIPT_INFO = TransactionFragment::class.java.name + ".RECEIPT_INFO"
        private val ARG_EDIT_AND_EXECUTE =
            TransactionFragment::class.java.name + ".EDIT_AND_EXECUTE"

        fun newInstance(
            transactionId: Int,
            isScheduled: Boolean,
            duplicate: Boolean,
            accountId: Int?,
            execute: Boolean,
            date: Date?
        ): TransactionFragment {
            val fragment = TransactionFragment()
            val args = Bundle()
            args.putInt(ARG_TRANSACTION_ID, transactionId)
            args.putBoolean(ARG_SCHEDULE_FLAG, isScheduled)
            args.putBoolean(ARG_DUPLICATE, duplicate)
            if (accountId != null) {
                args.putInt(ARG_ACCOUNT_ID, accountId)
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
