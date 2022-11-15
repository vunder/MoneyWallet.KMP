package ru.alexeystarchikov.moneywallet.preferences

import android.app.PendingIntent
import android.content.Context
import android.content.DialogInterface
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CompoundButton
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.hootsuite.nachos.terminator.ChipTerminatorHandler
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dialogs.AccountSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment.Companion.newInstance
import ru.alexeystarchikov.moneywallet.dialogs.CategorySelectionDialogFragment.CategorySelectionDialogListener
import ru.alexeystarchikov.moneywallet.dialogs.CategorySelectionDialogFragment.Companion.newInstance
import ru.alexeystarchikov.moneywallet.dialogs.ProjectSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.dialogs.ReceiverSelectionDialogFragment
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.viewModels.TransactionEditViewModel
import ru.alexeystarchikov.moneywallet.viewModels.ViewModelFactory
import ru.alexeystarchikov.moneywallet.databinding.FragmentShortcutEditBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class ShortcutEditFragment : FragmentBase() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private lateinit var viewModel: TransactionEditViewModel
    private var _binding: FragmentShortcutEditBinding? = null
    private val binding get() = _binding!!
    private var id: String = ""
    private var tagsAdapter: ArrayAdapter<String>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
        (viewModelFactory as? ViewModelFactory)?.clear()
        viewModel = ViewModelProvider(
            requireActivity(),
            viewModelFactory
        )[TransactionEditViewModel::class.java]
        viewModel.init(
            emptyGuid(),
            isDuplicate = false,
            isScheduledTransaction = false,
            schedule = false,
            editAndExecute = false,
            arguments = Bundle.EMPTY,
            autoGenerateNumber = false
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
        lifecycleScope.launchWhenStarted {
            binding.memoField.memo.textChangesFlow()
                .distinctUntilChanged()
                .collectLatest { memo -> viewModel.setMemo(memo) }
        }
        lifecycleScope.launchWhenStarted {
            binding.contactField.contact.textChangesFlow()
                .distinctUntilChanged()
                .collectLatest { contact -> viewModel.setContact(contact) }
        }
        with(binding.tagsField.tagsTextView) {
            addChipTerminator(',', ChipTerminatorHandler.BEHAVIOR_CHIPIFY_TO_TERMINATOR)
            addChipTerminator(';', ChipTerminatorHandler.BEHAVIOR_CHIPIFY_TO_TERMINATOR)
            addChipTerminator('\n', ChipTerminatorHandler.BEHAVIOR_CHIPIFY_TO_TERMINATOR)
            enableEditChipOnTouch(false, true)
            setOnFocusChangeListener { _, focus -> if (!focus) _binding?.tagsField?.tagsTextView?.chipifyAllUnterminatedTokens() } // binding can be null when closing page with focused Tags
        }
        lifecycleScope.launchWhenStarted {
            binding.tagsField.tagsTextView.textChangesFlow()
                .debounce(Settings.SEARCH_DELAY)
                .distinctUntilChanged()
                .filter { _binding != null }
                .collectLatest {
                    for (tag in binding.tagsField.tagsTextView.chipValues) {
                        if (tagsAdapter!!.getPosition(tag) < 0) tagsAdapter!!.add(tag)
                    }
                    viewModel.tags = binding.tagsField.tagsTextView.chipValues
                }
        }
        if (context != null) {
            tagsAdapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_dropdown_item_1line,
                database.tagDao.allTags
            )
            binding.tagsField.tagsTextView.setAdapter(tagsAdapter)
        }
        if (savedInstanceState != null) {
            id = ShortcutsHelper.getId(savedInstanceState)
        }
        reorderFields()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel.accountText()
            .observe(
                viewLifecycleOwner
            ) { text: String? -> binding.accountField.account.text = text }
        viewModel.amountText()
            .observe(
                viewLifecycleOwner
            ) { text: String? -> binding.amountField.amount.text = text }
        viewModel.accountBalanceText().observe(
            viewLifecycleOwner
        ) { text: String? -> binding.accountField.accountHeaderBalance.text = text }
        viewModel.categoryText().observe(
            viewLifecycleOwner
        ) { text: String? -> binding.categoryField.category.text = text }
        viewModel.receiverText().observe(
            viewLifecycleOwner
        ) { text: String? -> binding.receiverField.receiver.text = text }
        viewModel.projectText()
            .observe(
                viewLifecycleOwner
            ) { text: String? -> binding.projectField.project.text = text }
        viewModel.memo().observe(viewLifecycleOwner) { text: String? ->
            val oldText =
                if (binding.memoField.memo.text != null) binding.memoField.memo.text.toString() else null
            if (text != oldText) {
                binding.memoField.memo.setText(text)
            }
        }
        viewModel.confirmed().observe(
            viewLifecycleOwner
        ) { checked: Boolean? ->
            binding.confirmationAndLocationField.confirmation.isChecked = checked!!
        }
        viewModel.contact().observe(viewLifecycleOwner) { text: String? ->
            val oldText =
                if (binding.contactField.contact.text != null) binding.contactField.contact.text.toString() else null
            if (text != oldText) {
                binding.contactField.contact.setText(text)
            }
        }
        viewModel.tags().observe(viewLifecycleOwner) { tags ->
            if (!binding.tagsField.tagsTextView.chipValues.toTypedArray()
                    .contentEquals(tags.toTypedArray())
            ) {
                binding.tagsField.tagsTextView.setText(tags)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        ShortcutsHelper.setId(outState, id)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun amountClick() {
        if (activity == null) return
        val category = viewModel.category
        val negative: Boolean
        val amount = viewModel.amount
        negative = if (amount.compareTo(BigDecimal.ZERO) == 0) {
            category == null || !category.isIncome
        } else {
            amount < BigDecimal.ZERO
        }
        val dialog = newInstance(amount, viewModel.currency!!, negative)
        dialog.setAmountDialogListener { viewModel.amount = it }
        dialog.show(requireActivity().supportFragmentManager, "AmountEditDialog")
    }

    private fun receiverClick() {
        if (activity == null) return
        val fragment = ReceiverSelectionDialogFragment.newInstance(viewModel.receiver, true)
        fragment.setOnReceiverSelectionDialogListener { viewModel.receiver = it }
        fragment.show(requireActivity().supportFragmentManager, "Receiver")
    }

    private fun accountClick() {
        AccountSelectionDialogFragment.select(parentFragmentManager, viewModel.account)
            .doOnSuccess { account: Account? -> viewModel.account = account }
            .subscribe()
    }

    private fun categoryClick() {
        if (viewModel.hasSplits()) {
            if (context != null) {
                AlertDialog.Builder(requireContext())
                    .setMessage(ru.alexeystarchikov.moneywallet.R.string.splits_reset_ask)
                    .setPositiveButton(ru.alexeystarchikov.moneywallet.R.string.dialog_yes) { _: DialogInterface?, _: Int -> selectCategory() }
                    .setNegativeButton(ru.alexeystarchikov.moneywallet.R.string.dialog_no, null)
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
                    .setMessage(ru.alexeystarchikov.moneywallet.R.string.splits_reset_ask)
                    .setPositiveButton(ru.alexeystarchikov.moneywallet.R.string.dialog_yes) { _: DialogInterface?, _: Int -> viewModel.clearCategory() }
                    .setNegativeButton(ru.alexeystarchikov.moneywallet.R.string.dialog_no, null)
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
                    .setMessage(ru.alexeystarchikov.moneywallet.R.string.splits_reset_ask)
                    .setPositiveButton(ru.alexeystarchikov.moneywallet.R.string.dialog_yes) { _: DialogInterface?, _: Int -> selectProject() }
                    .setNegativeButton(ru.alexeystarchikov.moneywallet.R.string.dialog_no, null)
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
                    .setMessage(ru.alexeystarchikov.moneywallet.R.string.splits_reset_ask)
                    .setPositiveButton(ru.alexeystarchikov.moneywallet.R.string.dialog_yes) { _: DialogInterface?, _: Int -> viewModel.clearProject() }
                    .setNegativeButton(ru.alexeystarchikov.moneywallet.R.string.dialog_no, null)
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
                getString(ru.alexeystarchikov.moneywallet.R.string.prefs_shortcuts_edit_short_title_error)
            return
        }
        binding.shortTitleLayout.error = null
        if (binding.longTitle.text.isNullOrBlank()) {
            binding.longTitleLayout.error =
                getString(ru.alexeystarchikov.moneywallet.R.string.prefs_shortcuts_edit_long_title_error)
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
        requireActivity().onBackPressed()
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
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
            )
        shortcutManager.requestPinShortcut(info, successCallback.intentSender)
    }

    private fun selectCategory() {
        if (activity != null) {
            val fragment = newInstance(
                viewModel.category,
                viewModel.otherAccount,
                true
            )
            fragment.setOnCategorySelectionDialogListener(object : CategorySelectionDialogListener {
                override fun onCategorySelected(category: Category?) {
                    viewModel.category = category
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

    companion object {
        fun newInstance(): ShortcutEditFragment {
            val fragment = ShortcutEditFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
