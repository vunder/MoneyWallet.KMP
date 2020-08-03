package ru.alexeystarchikov.moneywallet

import android.Manifest
import android.app.Activity
import android.content.DialogInterface
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.view.*
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.preference.PreferenceManager
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import butterknife.BindView
import butterknife.ButterKnife
import butterknife.OnClick
import butterknife.Unbinder
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.google.android.material.tabs.TabLayoutMediator.TabConfigurationStrategy
import io.reactivex.Single
import io.reactivex.android.schedulers.AndroidSchedulers
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Dialogs.LocationSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.Preferences.ShortcutsHelper
import ru.alexeystarchikov.moneywallet.Services.ReceiptInfoService
import ru.alexeystarchikov.moneywallet.Services.ReceiptInfoService.Receipt
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel
import ru.alexeystarchikov.moneywallet.ViewModels.ViewModelFactory
import ru.alexeystarchikov.moneywallet.helpers.*
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class TransactionFragment : Fragment(), OnBackPressed {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var locationObserver: LocationObserver? = null
    private var optionsMenu: Menu? = null
    private var hasChanged = false
    private var forceClosure = false
    private var viewModel: TransactionEditViewModel? = null
    private var unbinder: Unbinder? = null
    private lateinit var observer: LifecycleObserver

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        forceClosure = false
        if (activity != null) {
            (requireActivity().application as App).appComponent.inject(this)
            if (viewModelFactory is ViewModelFactory) {
                (viewModelFactory as ViewModelFactory).clear()
            }
            viewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(TransactionEditViewModel::class.java)
        }
        if (arguments != null && savedInstanceState == null) {
            val transactionId = requireArguments().getInt(ARG_TRANSACTION_ID, 0)
            val duplicate = requireArguments().getBoolean(ARG_DUPLICATE, false)
            val scheduleMode = requireArguments().getBoolean(ARG_SCHEDULE_FLAG, false)
            val editAndExecute = requireArguments().getBoolean(ARG_EDIT_AND_EXECUTE, false)
            viewModel!!.init(transactionId, duplicate, scheduleMode, editAndExecute, arguments)
            val extras = activity?.intent?.extras
            if (extras != null) {
                if (extras.containsKey(TransactionActivity.EXTRA_RECEIPT_INFO)) {
                    scanSplits(extras.getString(TransactionActivity.EXTRA_RECEIPT_INFO))
                }
                //Initializing shortcut data
                if (ShortcutsHelper.hasData(extras)) {
                    viewModel!!.initFromTransaction(ShortcutsHelper.bundleToTransaction(extras), ShortcutsHelper.bundleToTags(extras))
                }
            }
        }
        observer = LifecycleObserver(
                requireActivity().activityResultRegistry,
                ActivityResultCallback { result ->
                    processQRCodeScanResult(result.resultCode, result.data)
                },
                ActivityResultCallback { allow ->
                    if (allow) {
                        val value = viewModel!!.canTrackLocation().value
                        if (value == true) {
                            lookupForLocation()
                        }
                    }
                })
        lifecycle.addObserver(observer)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (savedInstanceState == null && activity?.intent?.dataString == "SCAN_QR_CODE") {
            // Starting from "Scan QR Code" shortcut
            observer.scan()
        }
        viewModel!!.editMode().observe(viewLifecycleOwner, Observer { flag: Boolean ->
            activity?.setTitle(if (flag) R.string.transaction_edit_title else R.string.transaction_create_title)
        })
        viewModel!!.hasChanged().observe(viewLifecycleOwner, Observer { flag: Boolean -> hasChanged = flag })
        viewModel!!.canTrackLocation().observe(viewLifecycleOwner, Observer { trackLocation: Boolean ->
            if (trackLocation) {
                lookupForLocation()
            } else {
                stopLocation()
            }
        })
    }

    override fun onDestroyView() {
        if (unbinder != null) {
            unbinder!!.unbind()
        }
        super.onDestroyView()
    }

    private fun lookupForLocation() {
        if (activity != null) {
            if (ActivityCompat.checkSelfPermission(requireActivity(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_DENIED) {
                if (ActivityCompat.shouldShowRequestPermissionRationale(requireActivity(), Manifest.permission.ACCESS_FINE_LOCATION)) {
                    AlertDialog.Builder(requireActivity())
                            .setTitle(R.string.dialog_permissions_location_request_title)
                            .setMessage(R.string.dialog_permissions_location_request_message)
                            .setPositiveButton(R.string.dialog_permissions_request) { _: DialogInterface?, _: Int -> observer.requestLocationPermission() }
                            .setNegativeButton(R.string.dialog_permissions_deny, null)
                            .show()
                } else {
                    observer.requestLocationPermission()
                }
                return
            }
            if (locationObserver == null) {
                locationObserver = LocationObserver(activity)
            } else {
                locationObserver?.removeObserver(mLocationObserverOwner)
            }
            locationObserver?.observe(viewLifecycleOwner, mLocationObserverOwner)
        }
    }

    private fun stopLocation() {
        locationObserver?.removeObserver(mLocationObserverOwner)
    }

    private val mLocationObserverOwner: Observer<Location> = Observer { location -> viewModel?.location = location }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_transaction, menu)
        optionsMenu = menu
        viewModel!!.hasLocation().removeObservers(this)
        viewModel!!.hasLocation().observe(this, Observer { flag: Boolean? -> optionsMenu!!.findItem(R.id.menu_transaction_remove_location).isVisible = flag!! })
        viewModel!!.canChangeLocation().removeObservers(this)
        viewModel!!.canChangeLocation().observe(this, Observer { flag: Boolean? ->
            optionsMenu!!.findItem(R.id.menu_transaction_location).isVisible = flag!!
                    && context?.let { ActivityCompat.checkSelfPermission(it, Manifest.permission.ACCESS_FINE_LOCATION) } == PackageManager.PERMISSION_GRANTED
        })
        optionsMenu!!.findItem(R.id.menu_transaction_images).isVisible = !viewModel!!.isScheduledMode
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.menu_transaction_images -> {
                activity?.startActivity(TransactionImagesActivity.newIntent(context))
                return true
            }
            R.id.menu_transaction_location -> if (activity != null) {
                val dialog: LocationSelectionDialogFragment
                val location = viewModel!!.location
                dialog = if (location != null) {
                    LocationSelectionDialogFragment.newInstance(location.latitude, location.longitude)
                } else {
                    LocationSelectionDialogFragment.newInstance()
                }
                dialog.setOnLocationSelectionDialogListener { lat: Double, lon: Double -> viewModel?.setManualLocation(lat, lon) }
                dialog.show(requireActivity().supportFragmentManager, "LocationSelectionDialog")
            }
            R.id.menu_transaction_remove_location -> if (activity != null) {
                AlertDialog.Builder(requireActivity())
                        .setTitle(R.string.transaction_remove_location)
                        .setMessage(R.string.transaction_remove_location_message)
                        .setNegativeButton(R.string.dialog_cancel, null)
                        .setPositiveButton(R.string.transaction_remove_location) { _: DialogInterface?, _: Int -> viewModel?.removeLocation() }
                        .show()
            }
            R.id.menu_transaction_scan_qr -> observer.scan()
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
                    .setPositiveButton(R.string.transaction_editor_confirm_cancel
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

    @BindView(R.id.tabs)
    lateinit var tabLayout: TabLayout

    @BindView(R.id.viewpager)
    lateinit var mViewPager: ViewPager2
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        setHasOptionsMenu(true)
        val view = inflater.inflate(R.layout.fragment_transaction, container, false)
        unbinder = ButterKnife.bind(this, view)
        if (activity != null) {
            mViewPager.adapter = object : FragmentStateAdapter(requireActivity()) {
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
            TabLayoutMediator(tabLayout, mViewPager,
                    TabConfigurationStrategy { tab: TabLayout.Tab, position: Int ->
                        when (position) {
                            0 -> tab.setText(R.string.transaction_text)
                            1 -> tab.setText(R.string.splits_text)
                            2 -> tab.setText(R.string.recurring_text)
                        }
                    }
            ).attach()
        }
        return view
    }

    @OnClick(R.id.transaction_edit_save)
    fun saveTransactionClick() {
        if (activity == null) return
        viewModel?.save()?.filter { x: Boolean? -> x!! }?.doOnSuccess {
            activity?.setResult(Activity.RESULT_OK, Intent().apply { putExtra("Changed", hasChanged) })
            activity?.finish()
            hasChanged = false
        }?.subscribe()
    }

    private fun processQRCodeScanResult(resultCode: Int, data: Intent?) {
        if (resultCode == Activity.RESULT_OK && data != null) {
            val format = data.getStringExtra("SCAN_RESULT_FORMAT")
            if (!StringUtils.isEmpty(format) && format?.toUpperCase(Locale.getDefault())?.compareTo("QR_CODE") == 0) {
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
        if (StringUtils.isEmpty(content))
            return
        val receiptInfo = content!!.parseReceipt()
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
        if (context != null) {
            val preferences = PreferenceManager.getDefaultSharedPreferences(context)
            if (preferences.getBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, true)) {
                val svc = ReceiptInfoService()
                svc.login()
                        .retryWhen(RetryWithDelay(3, 1000))
                        .flatMap { logged: Boolean ->
                            if (logged) {
                                return@flatMap svc.checkReceipt(receiptInfo.fn, receiptInfo.fd, receiptInfo.fpd, receiptInfo.type, receiptInfo.date, receiptInfo.amount).retryWhen(RetryWithDelay(3, 1000))
                            }
                            Single.never<Boolean>()
                        }
                        .flatMap { present: Boolean ->
                            if (present) {
                                return@flatMap svc.getReceipt(receiptInfo.fn, receiptInfo.fd, receiptInfo.fpd).retryWhen(RetryWithDelay(3, 1000))
                            }
                            if (context != null) {
                                AlertDialog.Builder(requireContext())
                                        .setTitle(R.string.receipt_not_found_title)
                                        .setMessage(R.string.receipt_not_found_message)
                                        .setNeutralButton(R.string.dialog_ok, null)
                                        .show()
                            }
                            Single.never<Receipt?>()
                        }
                        .observeOn(AndroidSchedulers.mainThread())
                        .doOnSuccess { receipt: Receipt? ->
                            if (receipt?.items != null && context != null) {
                                viewModel!!.resetSplits()
                                val splits: MutableList<Split> = ArrayList()
                                for (item in receipt.items) {
                                    val split = Split()
                                    split.amount = BigDecimal.valueOf(item.sum)
                                    split.memo = """${item.price} x ${item.quantity}
${item.name}"""
                                    splits.add(split)
                                }
                                viewModel!!.addSplits(splits)
                            } else if (context != null && receipt?.skipError == false) {
                                AlertDialog.Builder(requireContext())
                                        .setTitle(R.string.receipt_no_data_title)
                                        .setMessage(R.string.receipt_no_data_message)
                                        .setNeutralButton(R.string.dialog_ok, null)
                                        .show()
                            }
                        }
                        .onErrorReturn {
                            if (context != null) {
                                AlertDialog.Builder(requireContext())
                                        .setTitle(R.string.receipt_error_title)
                                        .setMessage(R.string.receipt_error_message)
                                        .setNeutralButton(R.string.dialog_ok, null)
                                        .show()
                            }
                            return@onErrorReturn Receipt().apply { skipError = true }
                        }
                        .subscribe()
            }
        }
    }

    companion object {
        private val ARG_TRANSACTION_ID = TransactionFragment::class.java.name + ".TRANSACTION_ID"
        private val ARG_SCHEDULE_FLAG = TransactionFragment::class.java.name + ".SCHEDULE_FLAG"
        private val ARG_DUPLICATE = TransactionFragment::class.java.name + ".DUPLICATE"
        val ARG_DATE = TransactionFragment::class.java.name + ".DATE"
        val ARG_AMOUNT = TransactionFragment::class.java.name + ".AMOUNT"
        val ARG_ACCOUNT_ID = TransactionFragment::class.java.name + ".ACCOUNT_ID"
        private val ARG_RECEIPT_INFO = TransactionFragment::class.java.name + ".RECEIPT_INFO"
        private val ARG_EDIT_AND_EXECUTE = TransactionFragment::class.java.name + ".EDIT_AND_EXECUTE"
        fun newInstance(transactionId: Int, isScheduled: Boolean, duplicate: Boolean, accountId: Int?, execute: Boolean, date: Date?): TransactionFragment {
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

        fun newInstance(date: Date?, amount: BigDecimal?, receiptInfo: String?): TransactionFragment {
            val fragment = TransactionFragment()
            val args = Bundle()
            args.putSerializable(ARG_DATE, date)
            args.putSerializable(ARG_AMOUNT, amount)
            if (!StringUtils.isEmpty(receiptInfo)) {
                args.putString(ARG_RECEIPT_INFO, receiptInfo)
            }
            fragment.arguments = args
            return fragment
        }
    }

    class LifecycleObserver(
            private val registry: ActivityResultRegistry,
            private val scanCodeCallback: ActivityResultCallback<ActivityResult>,
            private val locationPermissionsCallback: ActivityResultCallback<Boolean>)
        : DefaultLifecycleObserver {
        private lateinit var scanLauncher: ActivityResultLauncher<Intent>
        private lateinit var locationPermissionsLauncher: ActivityResultLauncher<String>

        override fun onCreate(owner: LifecycleOwner) {
            scanLauncher = registry.register("${this.javaClass.simpleName}.ScanQRCode", owner, ActivityResultContracts.StartActivityForResult(), scanCodeCallback)
            locationPermissionsLauncher = registry.register("${this.javaClass.simpleName}.cationPermission", owner, ActivityResultContracts.RequestPermission(), locationPermissionsCallback)
        }

        fun scan() {
            val intent = Intent("com.google.zxing.client.android.SCAN").apply {
                putExtra("SCAN_MODE", "QR_CODE_MODE") // "PRODUCT_MODE for bar codes
            }
            try {
                scanLauncher.launch(intent)
            } catch (e: Exception) {
                val marketUri = Uri.parse("market://details?id=com.google.zxing.client.android")
                val marketIntent = Intent(Intent.ACTION_VIEW, marketUri)
                scanLauncher.launch(marketIntent)
            }
        }

        fun requestLocationPermission() {
            locationPermissionsLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }
}