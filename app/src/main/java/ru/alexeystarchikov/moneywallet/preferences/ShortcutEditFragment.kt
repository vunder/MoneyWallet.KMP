package ru.alexeystarchikov.moneywallet.preferences

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.DialogInterface
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.util.Log
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CompoundButton
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.view.allViews
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceManager
import com.google.android.material.chip.Chip
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentShortcutEditBinding
import ru.alexeystarchikov.moneywallet.dialogs.AccountSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.CategorySelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.CategorySelectionDialogFragment.CategorySelectionDialogListener
import ru.alexeystarchikov.moneywallet.dialogs.ProjectSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.ReceiverSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow
import ru.alexeystarchikov.moneywallet.viewModels.TransactionEditViewModel
import java.math.BigDecimal
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class ShortcutEditFragment : FragmentBase() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var preferenceAccessor: PreferenceAccessor

    private val viewModel: TransactionEditViewModel by activityViewModels()

    private var _binding: FragmentShortcutEditBinding? = null
    private val binding get() = _binding!!
    private var id: String = ""
    private var tagsAdapter: ArrayAdapter<String>? = null

    private val contactsPermissionObserver =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { allow ->
            if (allow) createContactsAdapter()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel.init(
            emptyGuid(),
            isDuplicate = false,
            isScheduledTransaction = false,
            schedule = false,
            editAndExecute = false,
            arguments = Bundle.EMPTY,
            autoGenerateNumber = false,
            context = requireContext()
        )
        requireActivity().intent?.extras?.let {
            val transaction = ShortcutsHelper.bundleToTransaction(it, database)
            val tags = ShortcutsHelper.bundleToTags(it)
            viewModel.initFromTransaction(transaction, tags)
            id = ShortcutsHelper.getId(it)
        }
        if (id.isBlank()) {
            id = Calendar.getInstance(Locale.getDefault()).time.time.toString()
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.N_MR1)
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentShortcutEditBinding.inflate(inflater, container, false)
        requireActivity().intent?.extras?.let {
            binding.shortTitle.setText(ShortcutsHelper.getShortTitle(it))
            binding.longTitle.setText(ShortcutsHelper.getLongTitle(it))
        }
        binding.amountField.amount.setOnClickListener { amountClick() }
        binding.receiverField.receiver.setOnClickListener { receiverClick() }
        binding.receiverField.receiverClear.setOnClickListener { viewModel.clearReceiver() }
        binding.accountField.account.setOnClickListener { accountClick() }
        binding.categoryField.category.setOnClickListener { categoryClick() }
        binding.categoryField.categoryClear.setOnClickListener { clearCategoryClick() }
        binding.projectField.project.setOnClickListener { projectClick() }
        binding.projectField.projectClear.setOnClickListener { clearProjectClick() }
        binding.confirmationAndLocationField.confirmation.setOnCheckedChangeListener { _: CompoundButton?, flag: Boolean ->
            viewModel.setConfirmed(
                flag
            )
        }
        binding.saveShortcut.setOnClickListener { saveShortcutClick() }
        binding.confirmationAndLocationField.useLocation.visibility = View.GONE
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.memoField.memo.textChangesFlow()
                    .distinctUntilChanged()
                    .collectLatest { memo -> viewModel.setMemo(memo) }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.contactField.contact.textChangesFlow()
                    .distinctUntilChanged()
                    .collectLatest {
                        if (PreferenceManager.getDefaultSharedPreferences(requireActivity())
                                .getBoolean(
                                    "use_contacts",
                                    false
                                ) && binding.contactField.contact.adapter == null
                        ) {
                            val hasContactsPermission = (ActivityCompat.checkSelfPermission(
                                requireActivity(),
                                Manifest.permission.READ_CONTACTS
                            )
                                    == PackageManager.PERMISSION_GRANTED)
                            if (!hasContactsPermission) {
                                if (ActivityCompat.shouldShowRequestPermissionRationale(
                                        requireActivity(),
                                        Manifest.permission.READ_CONTACTS
                                    )
                                ) {
                                    AlertDialog.Builder(requireActivity())
                                        .setTitle(R.string.dialog_permissions_contacts_request_title)
                                        .setMessage(R.string.dialog_permissions_contacts_request_message)
                                        .setPositiveButton(R.string.dialog_permissions_request) { _: DialogInterface?, _: Int ->
                                            contactsPermissionObserver.launch(
                                                Manifest.permission.READ_CONTACTS
                                            )
                                        }
                                        .setNegativeButton(R.string.dialog_permissions_deny, null)
                                        .setNeutralButton(R.string.dialog_permissions_never_ask) { _, _ ->
                                            PreferenceManager.getDefaultSharedPreferences(
                                                requireActivity()
                                            ).edit().putBoolean("use_contacts", false).apply()
                                        }
                                        .show()
                                } else {
                                    contactsPermissionObserver.launch(Manifest.permission.READ_CONTACTS)
                                }
                            }
                            createContactsAdapter()
                        }
                        viewModel.setContact(it)
                    }
            }
        }
        binding.tagsField.tagsTextView.setOnItemClickListener { _, _, position, _ ->
            val tag = tagsAdapter?.getItem(position) ?: return@setOnItemClickListener
            viewModel.tags = viewModel.tags.toMutableList().apply { add(tag) }
            tagsAdapter?.remove(tag)
            binding.tagsField.tagsTextView.text = null
        }
        binding.tagsField.tagsTextView.setOnFocusChangeListener { _, hasFocus ->
            // Adding new tag when loosing focus
            if (!hasFocus) {
                val tag = _binding?.tagsField?.tagsTextView?.text?.toString()
                    ?: return@setOnFocusChangeListener
                if (tag.isNotEmpty()) {
                    viewModel.tags = viewModel.tags.toMutableList().apply { add(tag) }
                    tagsAdapter?.remove(tag)
                    binding.tagsField.tagsTextView.text = null
                }
            }
        }
        binding.tagsField.tagsTextView.setOnEditorActionListener { _, actionId, event ->
            Log.d("Chip", "setOnEditorActionListener actionId=$actionId event=$event")
            if (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN) {
                val tag = binding.tagsField.tagsTextView.text.toString()
                tagsAdapter?.remove(tag)
                binding.tagsField.tagsTextView.text = null
                viewModel.tags = viewModel.tags.toMutableList().apply { add(tag) }
                return@setOnEditorActionListener true
            }
            return@setOnEditorActionListener false
        }

        tagsAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            database.tagDao.allTags
        )
        binding.tagsField.tagsTextView.setAdapter(tagsAdapter)

        if (savedInstanceState != null) {
            id = ShortcutsHelper.getId(savedInstanceState)
        }
        reorderFields()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val accountCurrency = viewModel.currencyFlow
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launch {
                    viewModel.accountFlow.collect { binding.accountField.account.text = it?.name }
                }
                launch {
                    combine(
                        accountCurrency,
                        viewModel.accountFlow.filterNotNull()
                    ) { currency, account ->
                        binding.accountField.accountHeaderBalance.text =
                            currency.amountToText(account.balance!!)
                    }.collectLatest { }
                }
                launch {
                    combine(accountCurrency, viewModel.amountFlow) { currency, amount ->
                        binding.amountField.amount.text = currency.amountToText(amount)
                    }.collectLatest { }
                }
                launch {
                    viewModel.categoryFlow.collect {
                        binding.categoryField.category.text = when (it) {
                            is TransactionEditViewModel.CategoryData.Category -> it.value.fullName
                            is TransactionEditViewModel.CategoryData.Transfer -> String.format(
                                "[%s]",
                                it.account.name
                            )

                            is TransactionEditViewModel.CategoryData.Splits -> getString(R.string.SplitText)
                            else -> getString(R.string.EmptyText)
                        }
                    }
                }
                launch {
                    viewModel.receiverFlow.collect {
                        binding.receiverField.receiver.text =
                            it?.name ?: getString(R.string.EmptyText)
                    }
                }
                launch {
                    viewModel.projectFlow.collect {
                        binding.projectField.project.text = when (it) {
                            is TransactionEditViewModel.ProjectData.Project -> it.value.fullName
                            is TransactionEditViewModel.ProjectData.Splits -> getString(R.string.SplitText)
                            else -> getString(R.string.EmptyText)
                        }
                    }
                }
                launch {
                    viewModel.memo().collect { text ->
                        val oldText =
                            if (binding.memoField.memo.text != null) binding.memoField.memo.text.toString() else null
                        if (text != oldText) {
                            binding.memoField.memo.setText(text)
                        }
                    }
                }
                launch {
                    viewModel.confirmed().collect {
                        binding.confirmationAndLocationField.confirmation.isChecked = it
                    }
                }
                launch {
                    viewModel.contact().collect { text ->
                        val oldText =
                            if (binding.contactField.contact.text != null) binding.contactField.contact.text.toString() else null
                        if (text != oldText) {
                            binding.contactField.contact.setText(text)
                        }
                    }
                }
                launch {
                    viewModel.tags().collect { tags ->
                        val chips = _binding?.tagsField?.tagsTags?.allViews
                            ?.map { it as? Chip }
                            ?.filterNotNull()
                            ?.toList() ?: return@collect

                        // Removing not existing tags
                        chips.filter { !tags.contains(it.text) }
                            .forEach {
                                _binding?.tagsField?.tagsTags?.removeView(it)
                                tagsAdapter?.add(it.text.toString())
                            }
                        val visibleTags = chips.map { it.text }
                        // Adding new tags
                        tags
                            .filter { !visibleTags.contains(it) }
                            .forEach { tag ->
                                val chip = Chip(context, null, R.style.Widget_Material3_Chip_Filter)
                                chip.text = tag
                                chip.isCloseIconVisible = true
                                // following lines are for the demo
                                chip.isClickable = true
                                chip.isCheckable = false
                                chip.setOnCloseIconClickListener {
                                    viewModel.tags = viewModel.tags.filter { it != tag }
                                }
                                binding.tagsField.tagsTags.addView(chip)
                            }
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        ShortcutsHelper.setId(outState, id)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        contactsPermissionObserver.unregister()
        _binding = null
    }

    private fun amountClick() {
        val category = viewModel.category
        val negative: Boolean
        val amount = viewModel.amount
        negative = if (amount.compareTo(BigDecimal.ZERO) == 0) {
            category == null || !category.isIncome
        } else {
            amount < BigDecimal.ZERO
        }
        lifecycleScope.launch {
            viewModel.currencyFlow
                .take(1)
                .flatMapLatest { currency ->
                    AmountDialogFragment.compute(
                        requireActivity().supportFragmentManager,
                        amount,
                        currency,
                        negative
                    )
                }
                .collect { viewModel.amount = it }
        }
    }

    private fun receiverClick() {
        if (activity == null) return
        val fragment = ReceiverSelectionDialogFragment.newInstance(viewModel.receiver, true)
        fragment.setOnReceiverSelectionDialogListener {
            viewModel.setReceiver(
                it,
                requireContext()
            )
        }
        fragment.show(requireActivity().supportFragmentManager, "Receiver")
    }

    private fun accountClick() {
        lifecycleScope.launch {
            AccountSelectionDialogFragment.select(parentFragmentManager, viewModel.account)
                .collect { viewModel.account = it }
        }
    }

    private fun categoryClick() {
        if (viewModel.hasSplits()) {
            if (context != null) {
                AlertDialog.Builder(requireContext())
                    .setMessage(R.string.splits_reset_ask)
                    .setPositiveButton(R.string.dialog_yes) { _: DialogInterface?, _: Int -> selectCategory() }
                    .setNegativeButton(R.string.dialog_no, null)
                    .show()
            }
        } else {
            selectCategory()
        }
    }

    private fun clearCategoryClick() {
        if (viewModel.hasSplits()) {
            if (context != null) {
                AlertDialog.Builder(requireContext())
                    .setMessage(R.string.splits_reset_ask)
                    .setPositiveButton(R.string.dialog_yes) { _: DialogInterface?, _: Int -> viewModel.clearCategory() }
                    .setNegativeButton(R.string.dialog_no, null)
                    .show()
            }
        } else {
            viewModel.clearCategory()
        }
    }

    private fun projectClick() {
        if (viewModel.hasSplits()) {
            if (context != null) {
                AlertDialog.Builder(requireContext())
                    .setMessage(R.string.splits_reset_ask)
                    .setPositiveButton(R.string.dialog_yes) { _: DialogInterface?, _: Int -> selectProject() }
                    .setNegativeButton(R.string.dialog_no, null)
                    .show()
            }
        } else {
            selectProject()
        }
    }

    private fun clearProjectClick() {
        if (viewModel.hasSplits()) {
            if (context != null) {
                AlertDialog.Builder(requireContext())
                    .setMessage(R.string.splits_reset_ask)
                    .setPositiveButton(R.string.dialog_yes) { _: DialogInterface?, _: Int -> viewModel.clearProject() }
                    .setNegativeButton(R.string.dialog_no, null)
                    .show()
            }
        } else {
            viewModel.clearProject()
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.N_MR1)
    private fun saveShortcutClick() {
        if (binding.shortTitle.text.isNullOrBlank()) {
            binding.shortTitleLayout.error =
                getString(R.string.prefs_shortcuts_edit_short_title_error)
            return
        }
        binding.shortTitleLayout.error = null
        if (binding.longTitle.text.isNullOrBlank()) {
            binding.longTitleLayout.error =
                getString(R.string.prefs_shortcuts_edit_long_title_error)
            return
        }
        binding.longTitleLayout.error = null
        val transaction = viewModel.asTransaction()
        val info = ShortcutsHelper.transactionToShortcut(
            requireContext(),
            id,
            binding.shortTitle.text.toString(),
            binding.longTitle.text.toString(),
            transaction,
            viewModel.tags
        )
        if (activity == null) return
        val shortcutManager = requireActivity().getSystemService(ShortcutManager::class.java)
            ?: return
        val shortcuts = shortcutManager.dynamicShortcuts
        //Finding existing index
        var index = -1
        for (i in shortcuts.indices) {
            if (shortcuts[i].id == id) {
                index = i
                break
            }
        }
        if (index >= 0) {
            shortcuts[index] = info
            shortcutManager.updateShortcuts(shortcuts)
        } else {
            shortcutManager.addDynamicShortcuts(listOf(info))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                pinShortcut(shortcutManager, info)
            }
        }
        requireActivity().onBackPressedDispatcher.onBackPressed()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun pinShortcut(shortcutManager: ShortcutManager, info: ShortcutInfo) {
        if (!shortcutManager.isRequestPinShortcutSupported)
            return
        val pinnedShortcutCallbackIntent = shortcutManager.createShortcutResultIntent(info)
        val successCallback =
            PendingIntent.getBroadcast(
                context,
                11111,
                pinnedShortcutCallbackIntent,
                PendingIntent.FLAG_IMMUTABLE
            )
        shortcutManager.requestPinShortcut(info, successCallback.intentSender)
    }

    private fun selectCategory() {
        if (activity != null) {
            val fragment = CategorySelectionDialogFragment.newInstance(
                viewModel.category,
                viewModel.otherAccount,
                true
            )
            fragment.setOnCategorySelectionDialogListener(object :
                CategorySelectionDialogListener {
                override fun onCategorySelected(category: Category?) {
                    viewModel.setCategory(category, requireContext())
                }

                override fun onAccountSelected(account: Account?) {
                    viewModel.otherAccount = account
                }
            })
            fragment.show(requireActivity().supportFragmentManager, "Category")
        }
    }

    private fun selectProject() {
        if (activity != null) {
            val fragment = ProjectSelectionDialogFragment.newInstance(viewModel.project)
            fragment.setOnProjectSelectionDialogListener { project: Project? ->
                viewModel.project = project
            }
            fragment.show(requireActivity().supportFragmentManager, "Project")
        }
    }

    private fun reorderFields() {
        if (context != null) {
            val views: MutableList<View> = ArrayList(binding.itemsLayout.childCount)
            // Shifting because of "short" and "long" title fields
            for (i in 3 until binding.itemsLayout.childCount) {
                val child = binding.itemsLayout.getChildAt(i)
                if (child.tag != null) {
                    views.add(child)
                }
            }
            val orderPrefs = requireContext().getSharedPreferences(
                PreferencesHelper.TRANSACTION_FIELDS_ORDER_CONTAINER,
                Context.MODE_PRIVATE
            )
            for (child in views) {
                val field = child.tag.toString()
                val position = orderPrefs.getInt(field, -1)
                if (position >= 0) {
                    binding.itemsLayout.removeView(child)
                    binding.itemsLayout.addView(
                        child,
                        position + 3
                    ) // Shifting because of "short" and "long" title fields and "line"
                }
            }
        }
    }

    private fun createContactsAdapter() {
        if (context == null) return
        val contactAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            contactList
        )
        binding.contactField.contact.setAdapter(contactAdapter)
    }

    private val contactList: List<String>
        get() {
            val contacts: MutableList<String> = ArrayList()
            activity?.let {
                try {
                    val cr = it.contentResolver
                    cr.query(ContactsContract.Contacts.CONTENT_URI, null, null, null, null)
                        .use { cur ->
                            val colIndex =
                                cur?.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME) ?: -1
                            if ((cur?.count ?: 0) > 0 && colIndex >= 0) {
                                while (cur!!.moveToNext()) {
                                    cur.getString(colIndex)?.let { name ->
                                        contacts.add(name)
                                    }
                                }
                            }
                        }
                } catch (_: Exception) {

                }
            }
            return contacts
        }

    companion object {
        fun newInstance(): ShortcutEditFragment {
            val fragment = ShortcutEditFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
